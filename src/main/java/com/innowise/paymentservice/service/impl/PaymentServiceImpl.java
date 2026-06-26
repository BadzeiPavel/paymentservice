package com.innowise.paymentservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.innowise.commonstarter.config.kafka.KafkaTopics;
import com.innowise.commonstarter.model.dto.event.PaymentCompletedEvent;
import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.client.RandomNumberClient;
import com.innowise.paymentservice.exception.DownstreamServiceException;
import com.innowise.paymentservice.exception.PaymentNotFoundException;
import com.innowise.paymentservice.exception.PaymentProcessingException;
import com.innowise.paymentservice.mapper.PaymentMapper;
import com.innowise.paymentservice.model.dto.PaymentDto;
import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import com.innowise.paymentservice.model.entity.Payment;
import com.innowise.paymentservice.repository.PaymentRepository;
import com.innowise.paymentservice.service.PaymentService;
import feign.FeignException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

  private final PaymentRepository paymentRepository;
  private final RandomNumberClient randomNumberClient;
  private final KafkaTemplate<String, PaymentCompletedEvent> kafkaTemplate;
  private final KafkaTopics kafkaTopics;
  private final PaymentMapper paymentMapper;
  private final ObjectMapper objectMapper;

  @Override
  @Transactional
  public PaymentResponse initiatePayment(PaymentRequest request, UUID userId) {
    PaymentDto paymentDto = PaymentDto.builder()
        .orderId(request.orderId())
        .userId(userId)
        .status(PaymentStatus.PENDING)
        .timestamp(Instant.now())
        .paymentAmount(request.amount())
        .build();

    Payment payment = paymentMapper.toEntity(paymentDto);
    payment = paymentRepository.save(payment);
    log.info("Payment initiated with id: {}, order: {}", payment.getId(), payment.getOrderId());

    try {
      PaymentStatus finalStatus = determinePaymentStatus();
      payment.setStatus(finalStatus);
      payment = paymentRepository.save(payment);

      log.info("Payment {} finalized with status: {}", payment.getId(), finalStatus);

      publishPaymentEvent(payment.getOrderId(), finalStatus);
    } catch (PaymentProcessingException e) {
      log.error("Payment processing failed: {}", e.getMessage());

      payment.setStatus(PaymentStatus.FAILED);
      payment = paymentRepository.save(payment);
      publishPaymentEvent(payment.getOrderId(), PaymentStatus.FAILED);
    }

    return paymentMapper.toResponse(payment);
  }

  private PaymentStatus determinePaymentStatus() {
    try {
      String response = randomNumberClient.getRandomNumber();
      int random = Integer.parseInt(response.trim());
      return (random % 2 == 0) ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
    } catch (FeignException e) {
      throw mapFeignException(e);
    } catch (Exception e) {
      log.error("Error processing random number API: {}", e.getMessage());
      throw new PaymentProcessingException("Failed to determine payment status", e);
    }
  }

  private PaymentProcessingException mapFeignException(FeignException e) {
    String message = extractExceptionMessage(e);
    return new PaymentProcessingException("Payment gateway error: " + e.status() + " – " + message);
  }

  private String extractExceptionMessage(FeignException e) {
    try {
      String json = e.contentUTF8();
      if (json != null && !json.isEmpty()) {
        JsonNode root = objectMapper.readTree(json);
        if (root.has("message")) {
          return root.get("message").asText();
        }
      }
    } catch (JsonProcessingException ex) {
      throw new DownstreamServiceException("Failed to parse json response");
    }
    return e.getMessage();
  }

  private void publishPaymentEvent(UUID orderId, PaymentStatus status) {
    PaymentCompletedEvent event = new PaymentCompletedEvent(orderId, status);
    kafkaTemplate.send(kafkaTopics.paymentEvents(), orderId.toString(), event);
    log.info("Published PaymentCompletedEvent to topic {} for order: {}",
        kafkaTopics.paymentEvents(), orderId);
  }

  @Override
  public PaymentResponse getPaymentById(UUID paymentId) {
    Payment payment = paymentRepository.findById(paymentId.toString())
        .orElseThrow(() -> new PaymentNotFoundException("Payment not found with id: " + paymentId));
    return paymentMapper.toResponse(payment);
  }

  @Override
  public List<PaymentResponse> getPayments(UUID orderId, String status, UUID userId) {
    List<Payment> payments;
    if (userId != null) {
      payments = paymentRepository.findByUserId(userId);
    } else {
      payments = paymentRepository.findAll();
    }
    return payments.stream()
        .filter(p -> orderId == null || p.getOrderId().equals(orderId))
        .filter(p -> status == null || p.getStatus().name().equals(status))
        .map(paymentMapper::toResponse)
        .toList();
  }

  @Override
  public SummaryResponse getUserSummary(UUID userId, Instant from, Instant to) {
    BigDecimal total = paymentRepository.getTotalPaymentAmountForUser(userId, from, to);
    return new SummaryResponse(total != null ? total : BigDecimal.ZERO);
  }

  @Override
  public SummaryResponse getOverallSummary(Instant from, Instant to) {
    BigDecimal total = paymentRepository.getTotalPaymentAmountOverall(from, to);
    return new SummaryResponse(total != null ? total : BigDecimal.ZERO);
  }
}