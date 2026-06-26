package com.innowise.paymentservice.service.impl.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

  static WireMockServer wireMock = new WireMockServer(wireMockConfig().dynamicPort());

  @Container
  static final MongoDBContainer mongoDB = new MongoDBContainer(DockerImageName.parse("mongo:6"));

  @Container
  static final KafkaContainer kafka = new KafkaContainer(
      DockerImageName.parse("apache/kafka:latest"));

  @BeforeAll
  static void startWireMock() {
    wireMock.start();
    WireMock.configureFor("localhost", wireMock.port());
  }

  @AfterAll
  static void stopWireMock() {
    wireMock.stop();
  }

  @DynamicPropertySource
  static void configure(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", mongoDB::getReplicaSetUrl);
    registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);

    registry.add("random-number-api.url", () -> "http://localhost:" + wireMock.port() + "/random");

    registry.add("jwt.secret",
        () -> "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2");
    registry.add("jwt.access-token-expiration", () -> "3600000");
    registry.add("jwt.refresh-token-expiration", () -> "86400000");
  }
}