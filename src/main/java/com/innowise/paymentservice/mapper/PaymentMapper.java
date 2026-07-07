package com.innowise.paymentservice.mapper;

import com.innowise.paymentservice.model.dto.PaymentDto;
import com.innowise.paymentservice.model.dto.response.PaymentResponse;
import com.innowise.paymentservice.model.entity.Payment;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

  @Mapping(target = "id", ignore = true)
  Payment toEntity(PaymentDto paymentDto);

  PaymentResponse toResponse(Payment payment);

  @Named("uuidToString")
  default String uuidToString(UUID uuid) {
    return uuid != null ? uuid.toString() : null;
  }

  @Named("stringToUuid")
  default UUID stringToUuid(String id) {
    return id != null ? UUID.fromString(id) : null;
  }
}