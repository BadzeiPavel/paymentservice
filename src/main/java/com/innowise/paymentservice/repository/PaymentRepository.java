package com.innowise.paymentservice.repository;

import com.innowise.paymentservice.model.entity.Payment;
import com.innowise.commonstarter.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends MongoRepository<Payment, String> {

  List<Payment> findByUserId(UUID userId);

  @Query("{ 'order_id': ?0 }")
  List<Payment> findByOrderId(UUID orderId);

  @Query("{ 'user_id': ?0, 'status': ?1 }")
  List<Payment> findByUserIdAndStatus(UUID userId, String status);

  @Query("{ 'status': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
  List<Payment> findByStatusAndTimestampBetween(PaymentStatus status, Instant from, Instant to);

  @Query("{ 'user_id': ?0, 'status': 'SUCCESS', 'timestamp': { $gte: ?1, $lte: ?2 } }")
  List<Payment> findSuccessPaymentsByUserAndTimestamp(UUID userId, Instant from, Instant to);

  default BigDecimal getTotalPaymentAmountForUser(UUID userId, Instant from, Instant to) {
    return findSuccessPaymentsByUserAndTimestamp(userId, from, to).stream()
        .map(Payment::getPaymentAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  default BigDecimal getTotalPaymentAmountOverall(Instant from, Instant to) {
    return findByStatusAndTimestampBetween(PaymentStatus.SUCCESS, from, to).stream()
        .map(Payment::getPaymentAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}