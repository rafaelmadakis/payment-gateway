package com.paymentgateway.exception;

import com.paymentgateway.domain.enums.PaymentStatus;

public class InvalidPaymentStateException extends RuntimeException {

    public InvalidPaymentStateException(PaymentStatus current, PaymentStatus target) {
        super("Cannot transition payment from " + current + " to " + target);
    }
}
