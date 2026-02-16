package com.paymentgateway.service.impl;

import com.paymentgateway.domain.entity.IdempotencyRecord;
import com.paymentgateway.domain.entity.Payment;
import com.paymentgateway.domain.enums.PaymentStatus;
import com.paymentgateway.domain.event.PaymentEvent;
import com.paymentgateway.dto.request.CreatePaymentRequest;
import com.paymentgateway.dto.response.PaymentResponse;
import com.paymentgateway.exception.DuplicatePaymentException;
import com.paymentgateway.exception.InvalidPaymentStateException;
import com.paymentgateway.exception.PaymentNotFoundException;
import com.paymentgateway.kafka.PaymentEventProducer;
import com.paymentgateway.repository.IdempotencyRepository;
import com.paymentgateway.repository.PaymentRepository;
import com.paymentgateway.service.PaymentProviderRouter;
import com.paymentgateway.service.PaymentService;
import com.paymentgateway.service.provider.PaymentProvider;
import com.paymentgateway.service.provider.PaymentProviderResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private static final Set<PaymentStatus> REFUNDABLE_STATUSES = Set.of(PaymentStatus.APPROVED);

    private final PaymentRepository paymentRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final PaymentProviderRouter providerRouter;
    private final PaymentEventProducer eventProducer;
    private final Counter paymentsCreatedCounter;
    private final Counter paymentsApprovedCounter;
    private final Counter paymentsDeclinedCounter;
    private final Counter paymentsFailedCounter;
    private final Timer paymentProcessingTimer;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                              IdempotencyRepository idempotencyRepository,
                              PaymentProviderRouter providerRouter,
                              PaymentEventProducer eventProducer,
                              MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.providerRouter = providerRouter;
        this.eventProducer = eventProducer;

        this.paymentsCreatedCounter = Counter.builder("payments.created")
                .description("Total payments created")
                .register(meterRegistry);
        this.paymentsApprovedCounter = Counter.builder("payments.approved")
                .description("Total payments approved")
                .register(meterRegistry);
        this.paymentsDeclinedCounter = Counter.builder("payments.declined")
                .description("Total payments declined")
                .register(meterRegistry);
        this.paymentsFailedCounter = Counter.builder("payments.failed")
                .description("Total payments failed")
                .register(meterRegistry);
        this.paymentProcessingTimer = Timer.builder("payments.processing.time")
                .description("Payment processing duration")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    public PaymentResponse createPayment(String idempotencyKey, CreatePaymentRequest request) {
        log.info("Creating payment with idempotencyKey={}", idempotencyKey);

        if (idempotencyRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.warn("Duplicate payment request with idempotencyKey={}", idempotencyKey);
            throw new DuplicatePaymentException(idempotencyKey);
        }

        Payment payment = new Payment();
        payment.setIdempotencyKey(idempotencyKey);
        payment.setAmount(request.amount());
        payment.setCurrency(request.currency());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setCustomerId(request.customerId());
        payment.setCustomerEmail(request.customerEmail());
        payment.setDescription(request.description());
        payment.setCardLastFour(request.cardLastFour());
        payment.setStatus(PaymentStatus.PENDING);

        payment = paymentRepository.save(payment);
        paymentsCreatedCounter.increment();

        PaymentResponse response = processWithProvider(payment);

        saveIdempotencyRecord(idempotencyKey, payment.getId());

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPayment(UUID paymentId) {
        Payment payment = findPaymentOrThrow(paymentId);
        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByCustomer(String customerId) {
        return paymentRepository.findByCustomerId(customerId).stream()
                .map(PaymentResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public PaymentResponse refundPayment(UUID paymentId) {
        Payment payment = findPaymentOrThrow(paymentId);

        if (!REFUNDABLE_STATUSES.contains(payment.getStatus())) {
            throw new InvalidPaymentStateException(payment.getStatus(), PaymentStatus.REFUNDED);
        }

        PaymentStatus previousStatus = payment.getStatus();
        PaymentProvider provider = providerRouter.route(payment.getPaymentMethod());
        PaymentProviderResponse providerResponse = provider.refundPayment(payment);

        if (providerResponse.success()) {
            payment.setStatus(PaymentStatus.REFUNDED);
            payment.setProviderTransactionId(providerResponse.transactionId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(providerResponse.failureReason());
            paymentsFailedCounter.increment();
        }

        payment = paymentRepository.save(payment);
        publishEvent(payment, previousStatus);

        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional
    public PaymentResponse handleProviderCallback(UUID paymentId, String providerTransactionId,
                                                  String status, String failureReason) {
        Payment payment = findPaymentOrThrow(paymentId);
        PaymentStatus previousStatus = payment.getStatus();

        PaymentStatus newStatus = PaymentStatus.valueOf(status.toUpperCase());
        payment.setStatus(newStatus);
        payment.setProviderTransactionId(providerTransactionId);

        if (failureReason != null) {
            payment.setFailureReason(failureReason);
        }

        switch (newStatus) {
            case APPROVED -> paymentsApprovedCounter.increment();
            case DECLINED -> paymentsDeclinedCounter.increment();
            case FAILED -> paymentsFailedCounter.increment();
            default -> { }
        }

        payment = paymentRepository.save(payment);
        publishEvent(payment, previousStatus);

        return PaymentResponse.fromEntity(payment);
    }

    private PaymentResponse processWithProvider(Payment payment) {
        return paymentProcessingTimer.record(() -> {
            PaymentStatus previousStatus = payment.getStatus();
            payment.setStatus(PaymentStatus.PROCESSING);
            paymentRepository.save(payment);
            publishEvent(payment, previousStatus);

            PaymentProvider provider = providerRouter.route(payment.getPaymentMethod());
            payment.setProviderType(provider.getProviderType());

            PaymentProviderResponse providerResponse = provider.processPayment(payment);

            PaymentStatus processingStatus = payment.getStatus();
            payment.setProviderTransactionId(providerResponse.transactionId());

            if (providerResponse.success()) {
                payment.setStatus(PaymentStatus.APPROVED);
                paymentsApprovedCounter.increment();
            } else {
                payment.setStatus(PaymentStatus.DECLINED);
                payment.setFailureReason(providerResponse.failureReason());
                paymentsDeclinedCounter.increment();
            }

            Payment savedPayment = paymentRepository.save(payment);
            publishEvent(savedPayment, processingStatus);

            return PaymentResponse.fromEntity(savedPayment);
        });
    }

    private void publishEvent(Payment payment, PaymentStatus previousStatus) {
        PaymentEvent event = PaymentEvent.of(
                payment.getId(),
                payment.getIdempotencyKey(),
                payment.getStatus(),
                previousStatus,
                payment.getAmount(),
                payment.getCurrency().name(),
                payment.getPaymentMethod(),
                payment.getProviderType(),
                payment.getCustomerId(),
                payment.getFailureReason()
        );
        eventProducer.publish(event);
    }

    private void saveIdempotencyRecord(String idempotencyKey, UUID paymentId) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setPaymentId(paymentId);
        record.setResponseStatus(201);
        idempotencyRepository.save(record);
    }

    private Payment findPaymentOrThrow(UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }
}
