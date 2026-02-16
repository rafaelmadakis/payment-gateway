package com.paymentgateway.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ProviderCallbackRequest(
        @NotNull(message = "Payment ID is required")
        UUID paymentId,

        @NotBlank(message = "Provider transaction ID is required")
        String providerTransactionId,

        @NotBlank(message = "Status is required")
        String status,

        String failureReason
) {}
