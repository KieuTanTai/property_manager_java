package com.example.shared.enums;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

public final class SystemRolePermissions {

    private static final Set<ESystemPermissionCode> CUSTOMER = EnumSet.of(
            ESystemPermissionCode.IDENTITY_READ_OWN, ESystemPermissionCode.PREMISE_RENT, ESystemPermissionCode.PREMISE_RETURN,
            ESystemPermissionCode.PREMISE_READ_LIST, ESystemPermissionCode.PREMISE_READ_OWN_RENTED,
            ESystemPermissionCode.CONTRACT_SIGN, ESystemPermissionCode.CONTRACT_TERMINATE, ESystemPermissionCode.CONTRACT_CANCEL,
            ESystemPermissionCode.CONTRACT_READ_OWN, ESystemPermissionCode.CONTRACT_REGULATION_READ_OWN,
            ESystemPermissionCode.CONTRACT_VIOLATION_READ_OWN, ESystemPermissionCode.CONTRACT_VIOLATION_PAY,
            ESystemPermissionCode.CONTRACT_VIOLATION_APPEAL, ESystemPermissionCode.INVOICE_READ_OWN,
            ESystemPermissionCode.INVOICE_PAY, ESystemPermissionCode.RECEIPT_READ_OWN, ESystemPermissionCode.TICKET_READ_OWN,
            ESystemPermissionCode.NOTIFICATION_READ_OWN);
    private static final Set<ESystemPermissionCode> EMPLOYEE = EnumSet.of(
            ESystemPermissionCode.PREMISE_WHITELIST_READ, ESystemPermissionCode.PREMISE_STATUS_UPDATE,
            ESystemPermissionCode.CONTRACT_READ_LIST, ESystemPermissionCode.CONTRACT_CREATE, ESystemPermissionCode.CONTRACT_UPDATE,
            ESystemPermissionCode.INVOICE_READ_LIST, ESystemPermissionCode.INVOICE_CREATE, ESystemPermissionCode.INVOICE_UPDATE,
            ESystemPermissionCode.INVOICE_STATUS_UPDATE, ESystemPermissionCode.TICKET_READ_OWN, ESystemPermissionCode.NOTIFICATION_READ_OWN);
    private static final Set<ESystemPermissionCode> INSPECTOR = EnumSet.of(
            ESystemPermissionCode.PREMISE_READ_LIST, ESystemPermissionCode.PREMISE_WHITELIST_READ,
            ESystemPermissionCode.CONTRACT_READ_LIST, ESystemPermissionCode.CONTRACT_REGULATION_READ,
            ESystemPermissionCode.CONTRACT_VIOLATION_READ, ESystemPermissionCode.INVOICE_READ_LIST,
            ESystemPermissionCode.RECEIPT_READ_LIST, ESystemPermissionCode.TICKET_VIOLATION_CREATE,
            ESystemPermissionCode.TICKET_READ_OWN, ESystemPermissionCode.NOTIFICATION_READ_OWN);
    private static final Set<ESystemPermissionCode> ADMIN;
    private static final Set<ESystemPermissionCode> MANAGER;

    static {
        ADMIN = EnumSet.allOf(ESystemPermissionCode.class);
        ADMIN.remove(ESystemPermissionCode.PREMISE_RENT);
        MANAGER = EnumSet.copyOf(ADMIN);
        MANAGER.removeAll(EnumSet.of(ESystemPermissionCode.IDENTITY_ROLE_CREATE, ESystemPermissionCode.IDENTITY_ROLE_UPDATE,
                ESystemPermissionCode.IDENTITY_ROLE_REVOKE, ESystemPermissionCode.IDENTITY_PERMISSION_CREATE,
                ESystemPermissionCode.IDENTITY_PERMISSION_UPDATE, ESystemPermissionCode.IDENTITY_PERMISSION_REVOKE));
    }

    private SystemRolePermissions() {
    }

    public static Set<ESystemPermissionCode> getPermissions(ESystemRoleCode role) {
        return switch (role) {
            case CUSTOMER ->
                Set.copyOf(CUSTOMER);
            case EMPLOYEE ->
                Set.copyOf(EMPLOYEE);
            case INSPECTOR ->
                Set.copyOf(INSPECTOR);
            case MANAGER ->
                Set.copyOf(MANAGER);
            case ADMIN ->
                Set.copyOf(ADMIN);
        };
    }
}
