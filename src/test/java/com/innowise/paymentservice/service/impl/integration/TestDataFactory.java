package com.innowise.paymentservice.service.impl.integration;

import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import java.math.BigDecimal;
import java.util.UUID;

public class TestDataFactory {

  public static PaymentRequest createPaymentRequest(UUID orderId, BigDecimal amount) {
    return new PaymentRequest(orderId, amount);
  }
}