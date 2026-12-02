package com.example.shared.enums;

public enum EReceiptPaymentMethod {
    VN_PAY,
    BANK,
    CASH;

    public static EReceiptPaymentMethod fromValue(String value) {
        return SnakeCaseEnum.fromSnakeCase(EReceiptPaymentMethod.class, value);
    }

    public String toValue() {
        return switch (this) {
            case VN_PAY -> "VnPay";
            case BANK -> "Bank";
            case CASH -> "Cash";
        };
    }
}
