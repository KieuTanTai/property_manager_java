package com.example.contract.model;

import com.example.shared.enums.EReceiptPaymentMethod;
import com.example.shared.enums.SnakeCaseEnum;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ReceiptMethodConverter implements AttributeConverter<EReceiptPaymentMethod, String> {

    public String convertToDatabaseColumn(EReceiptPaymentMethod v) {
        return v == null ? null : SnakeCaseEnum.toSnakeCase(v);
    }

    public EReceiptPaymentMethod convertToEntityAttribute(String v) {
        return v == null ? null : SnakeCaseEnum.fromSnakeCase(EReceiptPaymentMethod.class, v);
    }
}
