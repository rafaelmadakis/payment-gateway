package com.paymentgateway.service.provider;

import com.paymentgateway.domain.entity.Payment;
import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.domain.enums.ProviderType;
import java.util.Set;

public interface PaymentProvider {

    ProviderType getProviderType();

    Set<PaymentMethod> getSupportedMethods();

    PaymentProviderResponse processPayment(Payment payment);

    PaymentProviderResponse refundPayment(Payment payment);
}
