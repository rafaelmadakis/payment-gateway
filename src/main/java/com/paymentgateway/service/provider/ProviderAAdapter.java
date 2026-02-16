package com.paymentgateway.service.provider;

import com.paymentgateway.domain.entity.Payment;
import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.domain.enums.ProviderType;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ProviderAAdapter implements PaymentProvider {

    private static final Logger log = LoggerFactory.getLogger(ProviderAAdapter.class);
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000.00");

    @Override
    public ProviderType getProviderType() {
        return ProviderType.PROVIDER_A;
    }

    @Override
    public Set<PaymentMethod> getSupportedMethods() {
        return Set.of(PaymentMethod.CREDIT_CARD, PaymentMethod.DEBIT_CARD);
    }

    @Override
    public PaymentProviderResponse processPayment(Payment payment) {
        log.info("ProviderA processing payment {} for amount {}", payment.getId(), payment.getAmount());

        if (payment.getAmount().compareTo(MAX_AMOUNT) > 0) {
            return PaymentProviderResponse.declined(
                    UUID.randomUUID().toString(),
                    "Amount exceeds provider limit of " + MAX_AMOUNT
            );
        }

        String transactionId = "PVA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return PaymentProviderResponse.approved(transactionId);
    }

    @Override
    public PaymentProviderResponse refundPayment(Payment payment) {
        log.info("ProviderA refunding payment {}", payment.getId());
        String transactionId = "PVA-RF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return PaymentProviderResponse.approved(transactionId);
    }
}
