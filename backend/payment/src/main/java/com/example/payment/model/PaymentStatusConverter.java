package com.example.payment.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class PaymentStatusConverter implements AttributeConverter<EPaymentStatus, String> {
    @Override
    public String convertToDatabaseColumn(EPaymentStatus status) {
        return status == null ? null : status.value();
    }

    @Override
    public EPaymentStatus convertToEntityAttribute(String value) {
        return value == null ? null : EPaymentStatus.fromValue(value);
    }
}
