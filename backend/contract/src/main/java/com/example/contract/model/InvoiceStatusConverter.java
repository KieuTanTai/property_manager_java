package com.example.contract.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class InvoiceStatusConverter implements AttributeConverter<EInvoiceStatus, String> {

    public String convertToDatabaseColumn(EInvoiceStatus v) {
        return v == null ? null : v.name().toLowerCase();
    }

    public EInvoiceStatus convertToEntityAttribute(String v) {
        return v == null ? null : EInvoiceStatus.valueOf(v.toUpperCase());
    }
}
