package com.innowise.paymentservice;

import com.innowise.commonstarter.config.kafka.KafkaTopics;
import io.mongock.runner.springboot.EnableMongock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@EnableMongoRepositories
@EnableMongock
@EnableFeignClients
@ConfigurationPropertiesScan
@EnableConfigurationProperties(KafkaTopics.class)
@SpringBootApplication
public class PaymentserviceApplication {

  public static void main(String[] args) {
    SpringApplication.run(PaymentserviceApplication.class, args);
  }

}
