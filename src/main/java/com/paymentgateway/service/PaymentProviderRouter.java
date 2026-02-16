package com.paymentgateway.service;

import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.service.provider.PaymentProvider;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentProviderRouter {

    private static final Logger log = LoggerFactory.getLogger(PaymentProviderRouter.class);
    private final Map<PaymentMethod, PaymentProvider> providerMap;

    public PaymentProviderRouter(List<PaymentProvider> providers) {
        this.providerMap = providers.stream()
                .flatMap(provider -> provider.getSupportedMethods().stream()
                        .map(method -> Map.entry(method, provider)))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        log.info("Payment provider routing initialized: {}", providerMap.keySet());
    }

    public PaymentProvider route(PaymentMethod paymentMethod) {
        PaymentProvider provider = providerMap.get(paymentMethod);
        if (provider == null) {
            throw new IllegalArgumentException("No provider available for payment method: " + paymentMethod);
        }
        log.info("Routed payment method {} to provider {}", paymentMethod, provider.getProviderType());
        return provider;
    }
}
