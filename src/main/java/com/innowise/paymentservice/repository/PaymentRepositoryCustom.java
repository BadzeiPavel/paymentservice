package com.innowise.paymentservice.repository;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.model.entity.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentRepositoryCustom {

  List<Payment> findPayments(UUID userId, UUID orderId, PaymentStatus status);

  BigDecimal aggregateTotalAmountForUser(UUID userId, Instant from, Instant to);

  BigDecimal aggregateTotalAmountOverall(Instant from, Instant to);
}