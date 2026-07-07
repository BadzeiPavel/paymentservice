package com.innowise.paymentservice.service;

import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentService {

  PaymentResponse initiatePayment(PaymentRequest request, UUID userId);

  PaymentResponse getPaymentById(String paymentId);

  List<PaymentResponse> getPayments(UUID orderId, String status, UUID userId);

  SummaryResponse getUserSummary(UUID userId, Instant from, Instant to);

  SummaryResponse getOverallSummary(Instant from, Instant to);
}