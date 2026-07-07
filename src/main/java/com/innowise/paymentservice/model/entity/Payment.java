package com.innowise.paymentservice.model.entity;

import com.innowise.commonstarter.model.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@ToString
@Document(collection = "payments")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

  @Id
  private String id;

  @Field("order_id")
  private UUID orderId;

  @Field("user_id")
  private UUID userId;

  @Field("status")
  private PaymentStatus status;

  @Field("timestamp")
  private Instant timestamp;

  @Field("payment_amount")
  private BigDecimal paymentAmount;
}