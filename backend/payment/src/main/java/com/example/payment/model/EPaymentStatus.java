package com.example.payment.model;

public enum EPaymentStatus {
    PENDING("Pending"),
    SUCCEEDED("Succeeded"),
    FAILED("Failed"),
    EXPIRED("Expired"),
    NEEDS_REVIEW("NeedsReview");

    private final String value;

    EPaymentStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static EPaymentStatus fromValue(String value) {
        for (EPaymentStatus status : values()) {
            if (status.value.equalsIgnoreCase(value) || status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown payment status: " + value);
    }
}
