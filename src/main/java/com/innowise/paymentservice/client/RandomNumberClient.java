package com.innowise.paymentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "randomNumberClient", url = "${random-number-api.url}")
public interface RandomNumberClient {

  @GetMapping
  String getRandomNumber();
}