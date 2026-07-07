package com.innowise.paymentservice.service.impl.unit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.innowise.commonstarter.config.kafka.KafkaTopics;
import com.innowise.commonstarter.model.dto.event.PaymentCompletedEvent;
import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.client.RandomNumberClient;
import com.innowise.paymentservice.mapper.PaymentMapper;
import com.innowise.paymentservice.model.dto.PaymentDto;
import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import com.innowise.paymentservice.model.entity.Payment;
import com.innowise.paymentservice.repository.PaymentRepository;
import com.innowise.paymentservice.service.impl.PaymentServiceImpl;
import feign.FeignException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private RandomNumberClient randomNumberClient;

  @Mock
  private KafkaTemplate<String, PaymentCompletedEvent> kafkaTemplate;

  @Mock
  private KafkaTopics kafkaTopics;

  @Mock
  private PaymentMapper paymentMapper;

  @Mock
  private ObjectMapper objectMapper;

  @InjectMocks
  private PaymentServiceImpl paymentService;

  private UUID userId;
  private UUID orderId;
  private PaymentRequest request;
  private Payment payment;

  @BeforeEach
  void setUp() {
    userId = UUID.randomUUID();
    orderId = UUID.randomUUID();
    request = new PaymentRequest(orderId, BigDecimal.valueOf(100));
    payment = Payment.builder()
        .id(UUID.randomUUID().toString())
        .orderId(orderId)
        .userId(userId)
        .status(PaymentStatus.PENDING)
        .timestamp(Instant.now())
        .paymentAmount(request.amount())
        .build();
  }

  @Test
  void initiatePayment_shouldSavePendingAndCallApi_thenPublishEvent() {
    // Given
    when(paymentMapper.toEntity(any(PaymentDto.class))).thenReturn(payment);
    when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
    when(randomNumberClient.getRandomNumber()).thenReturn("5");
    when(kafkaTopics.paymentEvents()).thenReturn("payment-events");
    when(paymentMapper.toResponse(any(Payment.class))).thenReturn(
        new PaymentResponse(payment.getId(), payment.getOrderId(),
            payment.getUserId(), PaymentStatus.FAILED,
            payment.getTimestamp(), payment.getPaymentAmount())
    );

    // When
    PaymentResponse response = paymentService.initiatePayment(request, userId);

    // Then
    assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
    verify(paymentRepository, times(2)).save(any(Payment.class));
    verify(kafkaTemplate).send(eq("payment-events"), anyString(), any(PaymentCompletedEvent.class));
  }

  @Test
  void initiatePayment_shouldHandleExceptionFromApi_andSetStatusFailed() {
    when(paymentMapper.toEntity(any(PaymentDto.class))).thenReturn(payment);
    when(paymentRepository.save(any(Payment.class))).thenReturn(payment);
    when(randomNumberClient.getRandomNumber()).thenThrow(new RuntimeException("API error"));
    when(kafkaTopics.paymentEvents()).thenReturn("payment-events");
    PaymentResponse failedResponse = new PaymentResponse(
        payment.getId(), orderId, userId,
        PaymentStatus.FAILED, payment.getTimestamp(), payment.getPaymentAmount()
    );
    when(paymentMapper.toResponse(any(Payment.class))).thenReturn(failedResponse);

    PaymentResponse response = paymentService.initiatePayment(request, userId);

    assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
    verify(paymentRepository, times(2)).save(any(Payment.class));
    verify(kafkaTemplate).send(eq("payment-events"), anyString(), any(PaymentCompletedEvent.class));
  }

  @Test
  void initiatePayment_shouldHandleFeignException_withJsonMessage() throws Exception {
    when(paymentMapper.toEntity(any(PaymentDto.class))).thenReturn(payment);
    when(paymentRepository.save(any(Payment.class))).thenReturn(payment);

    FeignException feignException = mock(FeignException.class);
    when(feignException.status()).thenReturn(503);
    when(feignException.contentUTF8()).thenReturn("{\"message\":\"Service unavailable\"}");
    when(randomNumberClient.getRandomNumber()).thenThrow(feignException);

    JsonNode mockNode = mock(JsonNode.class);
    when(mockNode.has("message")).thenReturn(true);
    when(mockNode.get("message")).thenReturn(mock(JsonNode.class));
    when(mockNode.get("message").asText()).thenReturn("Service unavailable");
    when(objectMapper.readTree(anyString())).thenReturn(mockNode);

    when(kafkaTopics.paymentEvents()).thenReturn("payment-events");
    PaymentResponse failedResponse = new PaymentResponse(
        payment.getId(), orderId, userId,
        PaymentStatus.FAILED, payment.getTimestamp(), payment.getPaymentAmount()
    );
    when(paymentMapper.toResponse(any(Payment.class))).thenReturn(failedResponse);

    PaymentResponse response = paymentService.initiatePayment(request, userId);

    assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
    verify(paymentRepository, times(2)).save(any(Payment.class));
    verify(kafkaTemplate).send(eq("payment-events"), anyString(), any(PaymentCompletedEvent.class));
  }

  @Test
  void initiatePayment_shouldHandleFeignException_withNoMessageInJson() throws Exception {
    when(paymentMapper.toEntity(any(PaymentDto.class))).thenReturn(payment);
    when(paymentRepository.save(any(Payment.class))).thenReturn(payment);

    FeignException feignException = mock(FeignException.class);
    when(feignException.status()).thenReturn(400);
    when(feignException.contentUTF8()).thenReturn("{\"error\":\"Bad request\"}");
    when(feignException.getMessage()).thenReturn("Bad request");
    when(randomNumberClient.getRandomNumber()).thenThrow(feignException);

    JsonNode mockNode = mock(JsonNode.class);
    when(mockNode.has("message")).thenReturn(false);
    when(objectMapper.readTree(anyString())).thenReturn(mockNode);

    when(kafkaTopics.paymentEvents()).thenReturn("payment-events");
    when(paymentMapper.toResponse(any(Payment.class)))
        .thenReturn(new PaymentResponse(payment.getId(), orderId, userId,
            PaymentStatus.FAILED, payment.getTimestamp(), payment.getPaymentAmount()));

    PaymentResponse response = paymentService.initiatePayment(request, userId);

    assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
    verify(paymentRepository, times(2)).save(any(Payment.class));
    verify(kafkaTemplate).send(eq("payment-events"), anyString(), any(PaymentCompletedEvent.class));
  }

  @Test
  void getPaymentById_shouldReturnPayment_whenExists() {
    // Given
    String paymentId = payment.getId(); // it's a String
    when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
    when(paymentMapper.toResponse(payment)).thenReturn(
        new PaymentResponse(payment.getId(), payment.getOrderId(),
            payment.getUserId(), payment.getStatus(),
            payment.getTimestamp(), payment.getPaymentAmount())
    );

    // When
    PaymentResponse response = paymentService.getPaymentById(paymentId);

    // Then
    assertThat(response.id()).isEqualTo(payment.getId());
  }

  @Test
  void getPaymentById_shouldThrow_whenNotFound() {
    // Given
    String paymentId = UUID.randomUUID().toString();
    when(paymentRepository.findById(paymentId)).thenReturn(Optional.empty());

    // When / Then
    assertThatThrownBy(() -> paymentService.getPaymentById(paymentId))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Payment not found");
  }

  @Test
  void getPayments_shouldFilterByUserId() {
    // Given
    when(paymentRepository.findPayments(userId, null, null)).thenReturn(List.of(payment));
    when(paymentMapper.toResponse(payment))
        .thenReturn(new PaymentResponse(payment.getId(), orderId, userId,
            payment.getStatus(), payment.getTimestamp(), payment.getPaymentAmount()));

    // When
    List<PaymentResponse> responses = paymentService.getPayments(null, null, userId);

    // Then
    assertThat(responses).hasSize(1);
    verify(paymentRepository).findPayments(userId, null, null);
  }

  @Test
  void getPayments_shouldFilterByOrderIdAndStatus() {
    // Given
    when(paymentRepository.findPayments(userId, orderId, PaymentStatus.PENDING))
        .thenReturn(List.of(payment));
    when(paymentMapper.toResponse(payment))
        .thenReturn(new PaymentResponse(payment.getId(), orderId, userId,
            payment.getStatus(), payment.getTimestamp(), payment.getPaymentAmount()));

    // When
    List<PaymentResponse> responses = paymentService.getPayments(orderId, "PENDING", userId);

    // Then
    assertThat(responses).hasSize(1);
    verify(paymentRepository).findPayments(userId, orderId, PaymentStatus.PENDING);
  }

  @Test
  void getPayments_shouldReturnEmpty_whenNoFilterMatch() {
    // Given
    UUID randomOrderId = UUID.randomUUID();
    when(paymentRepository.findPayments(userId, randomOrderId, PaymentStatus.SUCCESS))
        .thenReturn(List.of());

    // When
    List<PaymentResponse> responses = paymentService.getPayments(randomOrderId, "SUCCESS", userId);

    // Then
    assertThat(responses).isEmpty();
    verify(paymentRepository).findPayments(userId, randomOrderId, PaymentStatus.SUCCESS);
  }

  @Test
  void getUserSummary_shouldReturnTotal() {
    // Given
    Instant from = Instant.now().minusSeconds(3600);
    Instant to = Instant.now();
    when(paymentRepository.aggregateTotalAmountForUser(userId, from, to))
        .thenReturn(BigDecimal.valueOf(1000));

    // When
    var summary = paymentService.getUserSummary(userId, from, to);

    // Then
    assertThat(summary.total()).isEqualByComparingTo(BigDecimal.valueOf(1000));
  }

  @Test
  void getUserSummary_shouldReturnZero_whenNoPayments() {
    // Given
    Instant from = Instant.now().minusSeconds(3600);
    Instant to = Instant.now();
    when(paymentRepository.aggregateTotalAmountForUser(userId, from, to))
        .thenReturn(BigDecimal.ZERO); // not null

    // When
    SummaryResponse summary = paymentService.getUserSummary(userId, from, to);

    // Then
    assertThat(summary.total()).isEqualByComparingTo(BigDecimal.ZERO);
  }

  @Test
  void getOverallSummary_shouldReturnTotal() {
    // Given
    Instant from = Instant.now().minusSeconds(3600);
    Instant to = Instant.now();
    when(paymentRepository.aggregateTotalAmountOverall(from, to))
        .thenReturn(BigDecimal.valueOf(5000));

    // When
    var summary = paymentService.getOverallSummary(from, to);

    // Then
    assertThat(summary.total()).isEqualByComparingTo(BigDecimal.valueOf(5000));
  }
}