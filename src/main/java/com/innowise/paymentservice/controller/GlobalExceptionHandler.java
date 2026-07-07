package com.innowise.paymentservice.controller;

import com.innowise.commonstarter.model.dto.response.ErrorResponse;
import com.innowise.paymentservice.exception.DownstreamServiceException;
import com.innowise.paymentservice.exception.PaymentNotFoundException;
import com.innowise.paymentservice.exception.PaymentProcessingException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  @ExceptionHandler(DownstreamServiceException.class)
  public ResponseEntity<ErrorResponse> handleDownstream(DownstreamServiceException ex,
      HttpServletRequest request) {
    return buildErrorResponse("Bad Gateway", ex.getMessage(), HttpStatus.BAD_GATEWAY, request);
  }

  @ExceptionHandler(PaymentNotFoundException.class)
  public ResponseEntity<ErrorResponse> handlePaymentNotFound(PaymentNotFoundException ex,
      HttpServletRequest request) {
    return buildErrorResponse("Not Found", ex.getMessage(), HttpStatus.NOT_FOUND, request);
  }

  @ExceptionHandler(PaymentProcessingException.class)
  public ResponseEntity<ErrorResponse> handlePaymentProcessing(PaymentProcessingException ex,
      HttpServletRequest request) {
    return buildErrorResponse("Payment Processing Error", ex.getMessage(), HttpStatus.BAD_GATEWAY,
        request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
      HttpServletRequest request) {
    String errors = ex.getBindingResult().getFieldErrors().stream()
        .map(e -> e.getField() + ": " + e.getDefaultMessage())
        .collect(Collectors.joining("; "));
    return buildErrorResponse("Validation Failed", errors, HttpStatus.BAD_REQUEST, request);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex,
      HttpServletRequest request) {
    return buildErrorResponse("Access Denied", "You do not have permission", HttpStatus.FORBIDDEN,
        request);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex,
      HttpServletRequest request) {
    return buildErrorResponse("Bad Request", ex.getMessage(), HttpStatus.BAD_REQUEST, request);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request) {
    return buildErrorResponse("Internal Server Error", "An unexpected error occurred",
        HttpStatus.INTERNAL_SERVER_ERROR, request);
  }

  private ResponseEntity<ErrorResponse> buildErrorResponse(String title, String message,
      HttpStatus status, HttpServletRequest request) {
    ErrorResponse response = ErrorResponse.builder()
        .title(title)
        .name(message)
        .status(status.value())
        .message(message)
        .path(request.getRequestURI())
        .timestamp(LocalDateTime.now())
        .build();
    return new ResponseEntity<>(response, status);
  }
}