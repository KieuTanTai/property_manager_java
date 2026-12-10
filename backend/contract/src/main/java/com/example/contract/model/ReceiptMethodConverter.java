package com.example.contract.model;

import com.example.shared.enums.EReceiptPaymentMethod;
import com.example.shared.enums.SnakeCaseEnum;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ReceiptMethodConverter implements AttributeConverter<EReceiptPaymentMethod, String> {

    public String convertToDatabaseColumn(EReceiptPaymentMethod v) {
        if (v == null) return null;
        return switch (v) {
            case VN_PAY -> "vnpay";
            case BANK -> "bank";
            case CASH -> "cash";
        };
    }

    public EReceiptPaymentMethod convertToEntityAttribute(String v) {
        return v == null ? null : SnakeCaseEnum.fromSnakeCase(EReceiptPaymentMethod.class, v);
    }
}
