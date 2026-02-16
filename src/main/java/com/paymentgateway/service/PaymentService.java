package com.paymentgateway.service;

import com.paymentgateway.dto.request.CreatePaymentRequest;
import com.paymentgateway.dto.response.PaymentResponse;
import java.util.List;
import java.util.UUID;

public interface PaymentService {

    PaymentResponse createPayment(String idempotencyKey, CreatePaymentRequest request);

    PaymentResponse getPayment(UUID paymentId);

    List<PaymentResponse> getPaymentsByCustomer(String customerId);

    PaymentResponse refundPayment(UUID paymentId);

    PaymentResponse handleProviderCallback(UUID paymentId, String providerTransactionId,
                                           String status, String failureReason);
}
