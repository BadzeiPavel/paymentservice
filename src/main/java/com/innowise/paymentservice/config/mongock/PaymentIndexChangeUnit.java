package com.innowise.paymentservice.config.mongock;

import io.mongock.api.annotations.ChangeUnit;
import io.mongock.api.annotations.Execution;
import io.mongock.api.annotations.RollbackExecution;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@ChangeUnit(id = "payment-indexes", order = "1", author = "pavel")
public class PaymentIndexChangeUnit {

  private static final String COLLECTION_NAME = "payments";

  @Execution
  public void createIndexes(MongoTemplate mongoTemplate) {
    mongoTemplate.indexOps(COLLECTION_NAME)
        .createIndex(new Index().on("user_id", Sort.Direction.ASC).named("idx_user_id"));
    mongoTemplate.indexOps(COLLECTION_NAME)
        .createIndex(new Index().on("order_id", Sort.Direction.ASC).named("idx_order_id"));
    mongoTemplate.indexOps(COLLECTION_NAME)
        .createIndex(new Index().on("status", Sort.Direction.ASC).named("idx_status"));
  }

  @RollbackExecution
  public void rollback(MongoTemplate mongoTemplate) {
    mongoTemplate.indexOps(COLLECTION_NAME).dropIndex("idx_user_id");
    mongoTemplate.indexOps(COLLECTION_NAME).dropIndex("idx_order_id");
    mongoTemplate.indexOps(COLLECTION_NAME).dropIndex("idx_status");
  }
}