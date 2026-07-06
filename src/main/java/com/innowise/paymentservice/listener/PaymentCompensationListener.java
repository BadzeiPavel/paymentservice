package com.innowise.paymentservice.listener;

import com.innowise.commonstarter.model.dto.event.PaymentCompensationEvent;
import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.model.entity.Payment;
import com.innowise.paymentservice.repository.PaymentRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentCompensationListener {

  private final PaymentRepository paymentRepository;

  @KafkaListener(topics = "${kafka.topics.payment-compensation}", groupId = "payment-service-compensation-group")
  @Transactional
  public void handleCompensation(PaymentCompensationEvent event) {
    log.info("Received compensation event for order: {}, reason: {}", event.orderId(),
        event.reason());

    List<Payment> payments = paymentRepository.findByOrderId(event.orderId());
    if (payments.isEmpty()) {
      log.warn("No payments found for order: {}", event.orderId());
      return;
    }

    for (Payment payment : payments) {
      switch (payment.getStatus()) {
        case SUCCESS -> log.warn("Payment {} is SUCCESS and cannot be rolled back. "
            + "Order update may have failed – manual reconciliation needed. "
            + "Accepted inconsistency window until manual check.", payment.getId());
        case PENDING -> {
          payment.setStatus(PaymentStatus.FAILED);
          paymentRepository.save(payment);
          log.info("Payment {} rolled back to FAILED", payment.getId());
        }
        case FAILED -> log.info("Payment {} already in status {}, no change", payment.getId(),
            payment.getStatus());
      }
    }
  }
}