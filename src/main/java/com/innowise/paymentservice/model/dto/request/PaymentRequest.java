package com.innowise.paymentservice.model.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequest(
    @NotNull(message = "Order id is required")
    UUID orderId,

    @NotNull(message = "Payment amount is required")
    @Positive(message = "Amount must be positive")
    BigDecimal amount
) {

}