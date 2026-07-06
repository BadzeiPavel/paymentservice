package com.innowise.paymentservice.repository;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import com.innowise.paymentservice.model.dto.TotalAmount;
import com.innowise.paymentservice.model.entity.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.ConvertOperators;
import org.springframework.data.mongodb.core.aggregation.GroupOperation;
import org.springframework.data.mongodb.core.aggregation.MatchOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepositoryCustom {

  private final MongoTemplate mongoTemplate;

  @Override
  public List<Payment> findPayments(UUID userId, UUID orderId, PaymentStatus status) {
    Query query = new Query();
    if (userId != null) {
      query.addCriteria(Criteria.where("user_id").is(userId));
    }
    if (orderId != null) {
      query.addCriteria(Criteria.where("order_id").is(orderId));
    }
    if (status != null) {
      query.addCriteria(Criteria.where("status").is(status.name()));
    }
    return mongoTemplate.find(query, Payment.class);
  }

  @Override
  public BigDecimal aggregateTotalAmountForUser(UUID userId, Instant from, Instant to) {

    Aggregation aggregation = Aggregation.newAggregation(
        Aggregation.match(
            Criteria.where("user_id").is(userId)
                .and("status").is(PaymentStatus.SUCCESS.name())
                .and("timestamp").gte(from).lte(to)
        ),
        Aggregation.project()
            .and(ConvertOperators.ToDecimal.toDecimal("$payment_amount"))
            .as("amount"),
        Aggregation.group()
            .sum("amount")
            .as("total")
    );

    TotalAmount result = mongoTemplate
        .aggregate(aggregation, Payment.class, TotalAmount.class)
        .getUniqueMappedResult();
    System.out.println("Hello: " + result.getTotal());
    mongoTemplate.getCollection("payments")
        .find()
        .forEach(doc -> System.out.println(doc.toJson()));
    return result == null ? BigDecimal.ZERO : result.getTotal();
  }

  @Override
  public BigDecimal aggregateTotalAmountOverall(Instant from, Instant to) {

    Aggregation aggregation = Aggregation.newAggregation(
        Aggregation.match(
            Criteria.where("status").is(PaymentStatus.SUCCESS.name())
                .and("timestamp").gte(from).lte(to)
        ),
        Aggregation.project()
            .and(ConvertOperators.ToDecimal.toDecimal("$payment_amount"))
            .as("amount"),
        Aggregation.group()
            .sum("amount")
            .as("total")
    );

    TotalAmount result = mongoTemplate
        .aggregate(aggregation, Payment.class, TotalAmount.class)
        .getUniqueMappedResult();
    System.out.println("Hello: " + result.getTotal());
    mongoTemplate.getCollection("payments")
        .find()
        .forEach(doc -> System.out.println(doc.toJson()));
    return result == null ? BigDecimal.ZERO : result.getTotal();
  }
}