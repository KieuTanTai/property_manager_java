package com.example.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.payment.model.EPaymentStatus;
import com.example.payment.utils.PaymentDescriptionHelper;
import com.example.payment.utils.VnpaySignatureHelper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.beans.factory.support.SimpleBeanDefinitionRegistry;
import org.springframework.util.LinkedMultiValueMap;

class PaymentApplicationTests {
    @Test
    void paymentComponentsHaveUniqueSpringBeanNames() {
        var registry = new SimpleBeanDefinitionRegistry();

        new ClassPathBeanDefinitionScanner(registry).scan("com.example.payment");

        assertTrue(registry.containsBeanDefinition("paymentApplication"));
        assertTrue(registry.containsBeanDefinition("paymentService"));
    }

    @Test
    void sanitizesVnpayOrderDescriptionsAndLimitsLength() {
        assertEquals("Tao hoa don ma 01", PaymentDescriptionHelper.sanitize("Tạo hóa đơn - mã #01"));
        assertEquals(255, PaymentDescriptionHelper.sanitize("x".repeat(300)).length());
    }

    @Test
    void validatesVnpaySignatureAgainstSortedQueryValues() {
        Map<String, String> signedValues = Map.of(
                "vnp_TxnRef", "123456",
                "vnp_OrderInfo", "Thanh toan nha");
        LinkedMultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        query.add("vnp_TxnRef", "123456");
        query.add("vnp_OrderInfo", "Thanh toan nha");
        query.add("vnp_SecureHash", VnpaySignatureHelper.sign(signedValues, "test-secret"));

        assertTrue(VnpaySignatureHelper.isValid(query, "test-secret"));
        query.set("vnp_TxnRef", "654321");
        assertFalse(VnpaySignatureHelper.isValid(query, "test-secret"));
    }

    @Test
    void parsesPaymentStatusWithoutCaseSensitivity() {
        assertEquals(EPaymentStatus.NEEDS_REVIEW, EPaymentStatus.fromValue("NeedsReview"));
        assertEquals(EPaymentStatus.SUCCEEDED, EPaymentStatus.fromValue("succeeded"));
    }
}
