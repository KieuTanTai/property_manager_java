package com.example.contract.presentation.controller;

import com.example.contract.application.OnlinePaymentApplication;
import java.net.URI;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/invoice")
public class OnlinePaymentController {
    private final OnlinePaymentApplication application;
    private final String frontendBaseUrl;

    public OnlinePaymentController(
            OnlinePaymentApplication application,
            @Value("${frontend.base-url:https://localhost:8443}") String frontendBaseUrl) {
        this.application = application;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @PostMapping("/online-payment/{invoiceId}/create")
    public Map<String, Object> createPayment(
            @PathVariable UUID invoiceId,
            @RequestHeader(value = "X-Authenticated-Account-Id", required = false) String accountHeader,
            HttpServletRequest request) {
        UUID accountId;
        try {
            accountId = UUID.fromString(Objects.requireNonNull(accountHeader));
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authenticated account is required to pay an invoice.", ex);
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String clientIpAddress = forwardedFor == null || forwardedFor.isBlank()
                ? request.getRemoteAddr() : forwardedFor.split(",", 2)[0].trim();
        String paymentUrl = application.createPaymentUrl(invoiceId, accountId, clientIpAddress);
        return Map.of("invoiceId", invoiceId, "paymentUrl", paymentUrl);
    }

    @GetMapping("/online-payment/status/{txnRef}")
    public ResponseEntity<Map<String, Object>> getPaymentStatus(@PathVariable String txnRef) {
        try {
            return ResponseEntity.ok(Map.of("completed", application.completePayment(txnRef)));
        } catch (IllegalStateException ex) {
            return ResponseEntity.ok(Map.of("completed", false, "failed", true, "message", ex.getMessage()));
        }
    }

    @GetMapping({"/payment-result", "/online-payment/return"})
    public ResponseEntity<Void> completePaymentAndRedirect(
            @org.springframework.web.bind.annotation.RequestParam(
                    value = "vnp_TxnRef", required = false) String txnRef) {
        if (txnRef == null || txnRef.isBlank()) {
            return redirect("/manager?invoicePayment=failed&module=invoices&invoiceTab=receipts");
        }
        try {
            if (application.completePayment(txnRef)) {
                return redirect("/manager?invoicePayment=success&module=invoices&invoiceTab=receipts");
            }
            return redirect("/manager?invoicePayment=pending&txnRef="
                    + java.net.URLEncoder.encode(txnRef, java.nio.charset.StandardCharsets.UTF_8)
                    + "&module=invoices&invoiceTab=receipts");
        } catch (IllegalStateException ex) {
            return redirect("/manager?invoicePayment=failed&module=invoices&invoiceTab=receipts");
        }
    }

    private ResponseEntity<Void> redirect(String path) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(frontendBaseUrl + path))
                .build();
    }
}
