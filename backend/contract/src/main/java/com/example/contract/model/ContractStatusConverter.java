package com.example.contract.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ContractStatusConverter implements AttributeConverter<EContractStatus, String> {

    public String convertToDatabaseColumn(EContractStatus v) {
        return v == null ? null : v.name().toLowerCase();
    }

    public EContractStatus convertToEntityAttribute(String v) {
        return v == null ? null : EContractStatus.valueOf(v.toUpperCase());
    }
}
