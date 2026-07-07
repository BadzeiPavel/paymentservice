package com.innowise.paymentservice.exception;

public class PaymentNotFoundException extends PaymentException {

  public PaymentNotFoundException(String message) {
    super(message);
  }
}