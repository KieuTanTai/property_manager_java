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
}
