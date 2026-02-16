package com.paymentgateway.domain.event;

import com.paymentgateway.domain.enums.PaymentMethod;
import com.paymentgateway.domain.enums.PaymentStatus;
import com.paymentgateway.domain.enums.ProviderType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentEvent(
        UUID paymentId,
        String idempotencyKey,
        PaymentStatus status,
        PaymentStatus previousStatus,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        ProviderType providerType,
        String customerId,
        String failureReason,
        LocalDateTime occurredAt
) {

    public static PaymentEvent of(UUID paymentId, String idempotencyKey, PaymentStatus status,
                                  PaymentStatus previousStatus, BigDecimal amount, String currency,
                                  PaymentMethod paymentMethod, ProviderType providerType,
                                  String customerId, String failureReason) {
        return new PaymentEvent(
                paymentId, idempotencyKey, status, previousStatus,
                amount, currency, paymentMethod, providerType,
                customerId, failureReason, LocalDateTime.now()
        );
    }
}
