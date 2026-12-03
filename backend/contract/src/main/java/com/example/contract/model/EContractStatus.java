package com.example.contract.model;

public enum EContractStatus {
    PENDING_APPROVAL, PENDING_SIGNATURE, CANCELED, EXPIRED, SIGNED, TERMINATED;

    public String toValue() {
        return switch (this) {
            case PENDING_APPROVAL -> "PendingApproval";
            case PENDING_SIGNATURE -> "PendingSignature";
            case CANCELED -> "Canceled";
            case EXPIRED -> "Expired";
            case SIGNED -> "Signed";
            case TERMINATED -> "Terminated";
        };
    }
}
