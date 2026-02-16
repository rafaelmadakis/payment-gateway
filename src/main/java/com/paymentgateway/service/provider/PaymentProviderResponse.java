package com.paymentgateway.service.provider;

public record PaymentProviderResponse(
        boolean success,
        String transactionId,
        String status,
        String failureReason
) {

    public static PaymentProviderResponse approved(String transactionId) {
        return new PaymentProviderResponse(true, transactionId, "APPROVED", null);
    }

    public static PaymentProviderResponse declined(String transactionId, String reason) {
        return new PaymentProviderResponse(false, transactionId, "DECLINED", reason);
    }

    public static PaymentProviderResponse failed(String reason) {
        return new PaymentProviderResponse(false, null, "FAILED", reason);
    }
}
