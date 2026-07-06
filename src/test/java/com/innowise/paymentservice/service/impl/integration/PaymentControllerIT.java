package com.innowise.paymentservice.service.impl.integration;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import com.innowise.paymentservice.model.entity.Payment;
import com.innowise.paymentservice.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

class PaymentControllerIT extends BaseControllerIT {

  @Autowired
  private PaymentRepository paymentRepository;

  private UUID orderId;
  private final UUID userId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @BeforeEach
  void setUp() {
    paymentRepository.deleteAll();
    orderId = UUID.randomUUID();
  }

  @Test
  void initiatePayment_shouldReturn202_andSetStatusBasedOnRandomApi() {
    stubFor(get(urlPathEqualTo("/random"))
        .willReturn(aResponse()
            .withStatus(200)
            .withBody("4")));

    PaymentRequest request = TestDataFactory.createPaymentRequest(orderId, BigDecimal.valueOf(150));
    HttpEntity<PaymentRequest> entity = createEntity(request);

    ResponseEntity<PaymentResponse> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments",
        HttpMethod.POST,
        entity,
        PaymentResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    PaymentResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.orderId()).isEqualTo(orderId);
    assertThat(body.userId()).isEqualTo(userId);
    assertThat(body.status()).isEqualTo(PaymentStatus.SUCCESS);
    assertThat(body.paymentAmount()).isEqualByComparingTo(BigDecimal.valueOf(150));
  }

  @Test
  void initiatePayment_shouldSetFailed_whenRandomIsOdd() {
    stubFor(get(urlPathEqualTo("/random"))
        .willReturn(aResponse()
            .withStatus(200)
            .withBody("7")));

    PaymentRequest request = TestDataFactory.createPaymentRequest(orderId, BigDecimal.valueOf(200));
    HttpEntity<PaymentRequest> entity = createEntity(request);

    ResponseEntity<PaymentResponse> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments",
        HttpMethod.POST,
        entity,
        PaymentResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().status()).isEqualTo(PaymentStatus.FAILED);
  }

  @Test
  void initiatePayment_shouldSetFailed_whenApiFails() {
    stubFor(get(urlPathEqualTo("/random"))
        .willReturn(aResponse()
            .withStatus(500)));

    PaymentRequest request = TestDataFactory.createPaymentRequest(orderId, BigDecimal.valueOf(100));
    HttpEntity<PaymentRequest> entity = createEntity(request);

    ResponseEntity<PaymentResponse> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments",
        HttpMethod.POST,
        entity,
        PaymentResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().status()).isEqualTo(PaymentStatus.FAILED);
  }

  @Test
  void getPaymentById_shouldReturnPayment() {
    Payment payment = Payment.builder()
        .id(UUID.randomUUID().toString())
        .orderId(orderId)
        .userId(userId)
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(100))
        .build();
    payment = paymentRepository.save(payment);

    ResponseEntity<PaymentResponse> response = restTemplate.getForEntity(
        baseUrl() + "/api/v1/payments/" + payment.getId(),
        PaymentResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().id()).isEqualTo(payment.getId());
    assertThat(response.getBody().userId()).isEqualTo(userId);
  }

  @Test
  void getPayments_shouldReturnList() {
    Payment p1 = Payment.builder()
        .orderId(orderId)
        .userId(userId)
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(100))
        .build();
    Payment p2 = Payment.builder()
        .orderId(orderId)
        .userId(userId)
        .status(PaymentStatus.FAILED)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(50))
        .build();
    paymentRepository.saveAll(List.of(p1, p2));

    ResponseEntity<PaymentResponse[]> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments",
        HttpMethod.GET,
        null,
        PaymentResponse[].class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).hasSize(2);
  }

  @Test
  void getPayments_shouldFilterByStatus() {
    Payment p1 = Payment.builder()
        .orderId(orderId)
        .userId(userId)
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(100))
        .build();
    paymentRepository.save(p1);

    ResponseEntity<PaymentResponse[]> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments?status=SUCCESS",
        HttpMethod.GET,
        null,
        PaymentResponse[].class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).allMatch(p -> p.status() == PaymentStatus.SUCCESS);
  }

  @Test
  void getUserSummary_shouldReturnTotalForUser() {
    Payment p1 = Payment.builder()
        .orderId(UUID.randomUUID())
        .userId(userId)
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(100))
        .build();
    Payment p2 = Payment.builder()
        .orderId(UUID.randomUUID())
        .userId(userId)
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now().minusSeconds(60))
        .paymentAmount(BigDecimal.valueOf(50))
        .build();
    paymentRepository.saveAll(List.of(p1, p2));

    System.out.println("Hello");
    paymentRepository.findAll().forEach(System.out::println);

    Instant from = Instant.now().minusSeconds(120);
    Instant to = Instant.now().plusSeconds(10);

    System.out.println(from);
    System.out.println(to);

    paymentRepository.findAll().forEach(p ->
        System.out.println(p.getTimestamp()));

    ResponseEntity<SummaryResponse> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments/users/" + userId + "/summary?from=" + from + "&to=" + to,
        HttpMethod.GET,
        null,
        SummaryResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().total()).isEqualByComparingTo(BigDecimal.valueOf(150));
  }

  @Test
  void getOverallSummary_shouldReturnTotal() {
    Payment p1 = Payment.builder()
        .orderId(UUID.randomUUID())
        .userId(UUID.randomUUID())
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(200))
        .build();
    Payment p2 = Payment.builder()
        .orderId(UUID.randomUUID())
        .userId(UUID.randomUUID())
        .status(PaymentStatus.SUCCESS)
        .timestamp(Instant.now())
        .paymentAmount(BigDecimal.valueOf(300))
        .build();
    paymentRepository.saveAll(List.of(p1, p2));

    Instant from = Instant.now().minusSeconds(60);
    Instant to = Instant.now().plusSeconds(10);

    ResponseEntity<SummaryResponse> response = restTemplate.exchange(
        baseUrl() + "/api/v1/payments/summary?from=" + from + "&to=" + to,
        HttpMethod.GET,
        null,
        SummaryResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().total()).isEqualByComparingTo(BigDecimal.valueOf(500));
  }
}