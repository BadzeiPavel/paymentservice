package com.innowise.paymentservice.controller;

import com.innowise.paymentservice.model.dto.request.PaymentRequest;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.dto.response.SummaryResponse;
import com.innowise.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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
    @PreAuthorize("hasRole('ADMIN') or #id.toString() == authentication.name")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable UUID id) {
        PaymentResponse payment = paymentService.getPaymentById(id);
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
    @PreAuthorize("hasRole('ADMIN') or #userId.toString() == authentication.name")
    public ResponseEntity<SummaryResponse> getUserSummary(
            @PathVariable UUID userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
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
}