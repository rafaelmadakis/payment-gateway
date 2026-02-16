package com.paymentgateway.exception;

public class ProviderException extends RuntimeException {

    public ProviderException(String providerName, String message) {
        super("Provider [" + providerName + "] error: " + message);
    }
}
