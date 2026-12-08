package com.example.gateway.application.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModuleProxyServiceTest {
    @Test
    void googleLoginIsPublicButOtherAccountOperationsRequireAuthentication() {
        assertTrue(ModuleProxyService.isPublic("POST", "/api/account/login/google"));
        assertFalse(ModuleProxyService.isPublic("PUT", "/api/account/password/change"));
    }

    @Test
    void paymentCallbacksArePublicButPaymentCreationRequiresAuthentication() {
        assertTrue(ModuleProxyService.isPublic("GET", "/api/payment/ipn"));
        assertTrue(ModuleProxyService.isPublic("GET", "/api/payment/return"));
        assertTrue(ModuleProxyService.isPublic("GET", "/api/invoice/payment-result"));
        assertFalse(ModuleProxyService.isPublic("POST", "/api/payment/create-url"));
    }
}
