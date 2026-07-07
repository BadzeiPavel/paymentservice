package com.innowise.paymentservice.controller;

import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import com.innowise.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

  private final PaymentService paymentService;

  @PostMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
  public ResponseEntity<PaymentResponse> initiatePayment(
      @Valid @RequestBody PaymentRequest request,
      Authentication authentication) {
    UUID userId = UUID.fromString((String) authentication.getPrincipal());
    PaymentResponse response = paymentService.initiatePayment(request, userId);
    return ResponseEntity.accepted().body(response);
  }

  @GetMapping("/{id}")
  public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable String id,
      Authentication auth) {
    UUID currentUserId = UUID.fromString(auth.getName());
    PaymentResponse payment = paymentService.getPaymentById(id);
    if (!payment.userId().equals(currentUserId) && !isAdmin(auth)) {
      throw new AccessDeniedException("Access denied");
    }

    return ResponseEntity.ok(payment);
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
  public ResponseEntity<List<PaymentResponse>> getPayments(
      @RequestParam(required = false) UUID orderId,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) UUID userId,
      Authentication authentication) {
    UUID currentUserId = UUID.fromString((String) authentication.getPrincipal());
    boolean isAdmin = authentication.getAuthorities().stream()
        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

    UUID effectiveUserId = isAdmin ? userId : currentUserId;
    if (!isAdmin && userId != null && !userId.equals(currentUserId)) {
      throw new AccessDeniedException("You can only view your own payments");
    }

    List<PaymentResponse> payments = paymentService.getPayments(orderId, status, effectiveUserId);
    return ResponseEntity.ok(payments);
  }

  @GetMapping("/users/{userId}/summary")
  public ResponseEntity<SummaryResponse> getUserSummary(
      @PathVariable UUID userId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
      Authentication auth) {
    UUID currentUserId = UUID.fromString(auth.getName());
    if (!currentUserId.equals(userId) && !isAdmin(auth)) {
      throw new AccessDeniedException("Access denied");
    }
    SummaryResponse summary = paymentService.getUserSummary(userId, from, to);
    return ResponseEntity.ok(summary);
  }

  @GetMapping("/summary")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<SummaryResponse> getOverallSummary(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
    SummaryResponse summary = paymentService.getOverallSummary(from, to);
    return ResponseEntity.ok(summary);
  }

  private boolean isAdmin(Authentication auth) {
    return auth.getAuthorities().stream()
        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
  }
}