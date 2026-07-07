package com.innowise.paymentservice.model.dto.response;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
    String id,
    UUID orderId,
    UUID userId,
    PaymentStatus status,
    Instant timestamp,
    BigDecimal paymentAmount
) {

}