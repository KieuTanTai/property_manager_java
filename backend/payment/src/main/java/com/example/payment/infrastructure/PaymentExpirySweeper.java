package com.example.payment.infrastructure;

import com.example.payment.application.PaymentService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PaymentExpirySweeper {
    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentExpirySweeper.class);
    private final PaymentService application;

    public PaymentExpirySweeper(PaymentService application) {
        this.application = application;
    }

    @Scheduled(fixedDelay = 300_000)
    public void expireStalePayments() {
        try {
            int expired = application.expireStalePending(LocalDateTime.now(ZoneOffset.UTC));
            if (expired > 0) LOGGER.info("Expired {} abandoned payment transaction(s).", expired);
        } catch (Exception ex) {
            LOGGER.error("Payment expiry sweep failed.", ex);
        }
    }
}
