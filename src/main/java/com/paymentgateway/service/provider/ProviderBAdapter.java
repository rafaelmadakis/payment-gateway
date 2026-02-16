package com.paymentgateway.service.provider;

import com.paymentgateway.domain.entity.Payment;
import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.domain.enums.ProviderType;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ProviderBAdapter implements PaymentProvider {

    private static final Logger log = LoggerFactory.getLogger(ProviderBAdapter.class);

    @Override
    public ProviderType getProviderType() {
        return ProviderType.PROVIDER_B;
    }

    @Override
    public Set<PaymentMethod> getSupportedMethods() {
        return Set.of(PaymentMethod.PIX, PaymentMethod.BANK_SLIP);
    }

    @Override
    public PaymentProviderResponse processPayment(Payment payment) {
        log.info("ProviderB processing payment {} for amount {}", payment.getId(), payment.getAmount());

        String transactionId = "PVB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return PaymentProviderResponse.approved(transactionId);
    }

    @Override
    public PaymentProviderResponse refundPayment(Payment payment) {
        log.info("ProviderB refunding payment {}", payment.getId());
        String transactionId = "PVB-RF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return PaymentProviderResponse.approved(transactionId);
    }
}
