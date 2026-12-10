package com.example.payment.model;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vnpay")
public record VnpaySettings(
        String tmnCode,
        String hashSecret,
        String baseUrl,
        String callbackUrl,
        String callerResultUrl,
        String version,
        String orderType,
        boolean localSimulatePendingReturn) {
}
