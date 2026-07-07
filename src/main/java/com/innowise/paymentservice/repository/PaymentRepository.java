package com.innowise.paymentservice.repository;

import com.innowise.paymentservice.model.entity.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends MongoRepository<Payment, String>,
    PaymentRepositoryCustom {

  @Query("{ 'order_id': ?0 }")
  List<Payment> findByOrderId(UUID orderId);

  @Query("{ '_id': ?0 }")
  Optional<Payment> findByIdString(String id);
}