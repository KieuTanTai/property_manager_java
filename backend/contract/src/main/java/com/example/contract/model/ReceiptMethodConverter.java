package com.example.contract.model;

import com.example.shared.enums.EReceiptPaymentMethod;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ReceiptMethodConverter implements AttributeConverter<EReceiptPaymentMethod, String> {

    public String convertToDatabaseColumn(EReceiptPaymentMethod v) {
        // Match the existing .NET database representation (Cash, Bank, VnPay).
        return v == null ? null : v.toValue();
    }

    public EReceiptPaymentMethod convertToEntityAttribute(String v) {
        return v == null ? null : EReceiptPaymentMethod.fromValue(v);
    }
}
