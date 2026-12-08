package com.example.payment.presentation;

import com.example.payment.application.PaymentService;
import com.example.payment.model.EPaymentStatus;
import com.example.payment.model.IpnResult;
import com.example.payment.model.PaymentTransactionModel;
import com.example.payment.model.VnpaySettings;
import com.example.payment.presentation.dto.RecordCreatePaymentRequest;
import com.example.payment.presentation.dto.RecordInvoicePaymentStatusResponse;
import com.example.payment.presentation.dto.RecordPaymentResponse;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.MultiValueMap;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {
    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService application;
    private final VnpaySettings settings;
    private final String internalApiKey;
    private final String frontendBaseUrl;

    public PaymentController(
            PaymentService application,
            VnpaySettings settings,
            @Value("${internal-api.key:}") String internalApiKey,
            @Value("${frontend.base-url:https://localhost:8443}") String frontendBaseUrl) {
        this.application = application;
        this.settings = settings;
        this.internalApiKey = internalApiKey;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @PostMapping("/create-url")
    public RecordPaymentResponse createPaymentUrl(
            @Valid @RequestBody RecordCreatePaymentRequest request,
            @org.springframework.web.bind.annotation.RequestHeader(
                    value = "X-Internal-Api-Key", required = false) String suppliedKey,
            HttpServletRequest servletRequest) {
        if (!isValidInternalKey(suppliedKey)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Internal Payment API key is invalid.");
        }
        try {
            var result = application.createPaymentUrl(
                    request.invoiceId(),
                    request.accountId(),
                    request.amount(),
                    request.description(),
                    request.bankCode(),
                    request.language(),
                    clientIpAddress(servletRequest));
            return RecordPaymentResponse.from(result.transaction(), result.paymentUrl());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @GetMapping("/ipn")
    public ResponseEntity<java.util.Map<String, String>> processIpn(
            @RequestParam MultiValueMap<String, String> query) {
        try {
            IpnResult result = application.processIpn(query);
            return ResponseEntity.ok(java.util.Map.of(
                    "RspCode", String.format("%02d", result.responseCode()),
                    "Message", result.message()));
        } catch (Exception ex) {
            LOGGER.error("VNPAY IPN processing failed.", ex);
            return ResponseEntity.ok(java.util.Map.of("RspCode", "99", "Message", "Unprocessed"));
        }
    }

    @GetMapping("/return")
    public ResponseEntity<Void> paymentReturn(HttpServletRequest request) {
        String txnRef = request.getParameter("vnp_TxnRef");
        String failedUrl = frontendBaseUrl
                + "/manager?invoicePayment=failed&module=invoices&invoiceTab=receipts";
        if (txnRef == null || txnRef.isBlank()) return redirect(failedUrl);

        MultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        request.getParameterMap().forEach((name, values) -> {
            for (String value : values) query.add(name, value);
        });

        final boolean succeeded;
        try {
            succeeded = application.processBrowserReturn(query);
        } catch (RuntimeException ex) {
            LOGGER.error("VNPay browser return processing failed for transaction {}.", txnRef, ex);
            return ResponseEntity.internalServerError().build();
        }
        if (!succeeded) return redirect(failedUrl);

        String queryString = request.getQueryString();
        if (settings.callerResultUrl() != null && !settings.callerResultUrl().isBlank()) {
            return redirect(settings.callerResultUrl().replaceAll("/+$", "")
                    + (queryString == null ? "" : "?" + queryString));
        }
        return redirect(frontendBaseUrl
                + "/manager?invoicePayment=success&module=invoices&invoiceTab=receipts");
    }

    @GetMapping("/{paymentTransactionId}")
    public ResponseEntity<RecordPaymentResponse> getById(@PathVariable UUID paymentTransactionId) {
        PaymentTransactionModel transaction = application.getById(paymentTransactionId);
        return transaction == null
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(RecordPaymentResponse.from(transaction, null));
    }

    @GetMapping("/by-txn-ref/{txnRef}")
    public ResponseEntity<RecordPaymentResponse> getByTxnRef(@PathVariable String txnRef) {
        PaymentTransactionModel transaction = application.getByTxnRef(txnRef);
        return transaction == null
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(RecordPaymentResponse.from(transaction, null));
    }

    @GetMapping("/receipt/by-txn-ref/{txnRef}")
    public ResponseEntity<?> getSuccessfulReceiptRecord(
            @PathVariable String txnRef,
            @org.springframework.web.bind.annotation.RequestHeader(
                    value = "X-Internal-Api-Key", required = false) String suppliedKey) {
        if (!isValidInternalKey(suppliedKey)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Internal Payment API key is invalid.");
        }
        PaymentTransactionModel transaction = application.getByTxnRef(txnRef);
        if (transaction == null) return ResponseEntity.notFound().build();
        if (!transaction.isSucceeded()) {
            return transaction.isFinalized()
                    ? ResponseEntity.unprocessableEntity()
                            .body("Payment finished with status " + transaction.getPaymentStatus().value() + ".")
                    : ResponseEntity.status(HttpStatus.CONFLICT).body("Payment has not been confirmed yet.");
        }
        var record = application.getSuccessfulReceiptRecord(txnRef);
        return record == null
                ? ResponseEntity.status(HttpStatus.CONFLICT).body("Payment has not been confirmed yet.")
                : ResponseEntity.ok(record);
    }

    @GetMapping("/by-invoice/{invoiceId}")
    public ResponseEntity<List<RecordPaymentResponse>> getByInvoiceId(@PathVariable UUID invoiceId) {
        List<PaymentTransactionModel> transactions = application.getByInvoiceId(invoiceId);
        if (transactions.isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(transactions.stream()
                .map(transaction -> RecordPaymentResponse.from(transaction, null)).toList());
    }

    @GetMapping("/by-invoice/{invoiceId}/status")
    public RecordInvoicePaymentStatusResponse getInvoicePaymentStatus(@PathVariable UUID invoiceId) {
        return RecordInvoicePaymentStatusResponse.from(
                invoiceId, application.getInvoicePaymentStatus(invoiceId));
    }

    @GetMapping("/by-account/{accountId}")
    public ResponseEntity<?> getByAccount(
            @PathVariable UUID accountId,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        try {
            var page = application.getPageByAccount(cursor, pageSize, accountId);
            return page.items().isEmpty()
                    ? ResponseEntity.notFound().build()
                    : ResponseEntity.ok(mapPage(page));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<?> getByStatus(
            @PathVariable String status,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        try {
            EPaymentStatus parsedStatus = EPaymentStatus.fromValue(status);
            var page = application.getPageByStatus(cursor, pageSize, parsedStatus);
            return page.items().isEmpty()
                    ? ResponseEntity.notFound().build()
                    : ResponseEntity.ok(mapPage(page));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    private boolean isValidInternalKey(String suppliedKey) {
        if (internalApiKey == null || internalApiKey.isBlank() || suppliedKey == null) return false;
        return java.security.MessageDigest.isEqual(
                internalApiKey.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                suppliedKey.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static ResponseEntity<Void> redirect(String location) {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(location)).build();
    }

    private static String clientIpAddress(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String address = forwardedFor == null || forwardedFor.isBlank()
                ? request.getRemoteAddr()
                : forwardedFor.split(",", 2)[0].trim();
        return address == null || address.isBlank() ? "127.0.0.1" : address;
    }

    private static RecordBaseCursorPage<RecordPaymentResponse> mapPage(
            RecordBaseCursorPage<PaymentTransactionModel> page) {
        return new RecordBaseCursorPage<>(
                page.items().stream().map(transaction -> RecordPaymentResponse.from(transaction, null)).toList(),
                page.nextCursor(),
                page.isHasMore());
    }
}
