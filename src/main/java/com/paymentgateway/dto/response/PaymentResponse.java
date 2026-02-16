package com.paymentgateway.dto.response;

import com.paymentgateway.domain.entity.Payment;
import com.paymentgateway.domain.enums.Currency;
import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.domain.enums.PaymentStatus;
import com.paymentgateway.domain.enums.ProviderType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        String idempotencyKey,
        BigDecimal amount,
        Currency currency,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        ProviderType providerType,
        String providerTransactionId,
        String customerId,
        String customerEmail,
        String description,
        String cardLastFour,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static PaymentResponse fromEntity(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getIdempotencyKey(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getProviderType(),
                payment.getProviderTransactionId(),
                payment.getCustomerId(),
                payment.getCustomerEmail(),
                payment.getDescription(),
                payment.getCardLastFour(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
