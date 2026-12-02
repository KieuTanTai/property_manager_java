package com.example.shared;

import com.example.shared.validate.SharedValidationMethods;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedValidationMethodsTest {
    @Test
    void validatesEmailAndIdentityCode() {
        assertTrue(SharedValidationMethods.isValidEmail("user@example.com"));
        assertFalse(SharedValidationMethods.isValidEmail("not-an-email"));
        assertTrue(SharedValidationMethods.isValidIdentityCode("123456789012"));
        assertFalse(SharedValidationMethods.isValidIdentityCode("123"));
    }
}
