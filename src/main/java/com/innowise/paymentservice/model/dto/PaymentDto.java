package com.innowise.paymentservice.model.dto;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Builder
public record PaymentDto(
    String id,
    UUID orderId,
    UUID userId,
    PaymentStatus status,
    Instant timestamp,
    BigDecimal paymentAmount
) {

}
