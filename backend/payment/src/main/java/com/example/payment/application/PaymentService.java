package com.example.payment.application;

import com.example.payment.model.EPaymentStatus;
import com.example.payment.model.IpnResult;
import com.example.payment.model.PaymentOutboxModel;
import com.example.payment.model.PaymentSettlement;
import com.example.payment.model.PaymentTransactionModel;
import com.example.payment.model.PaymentUrlResult;
import com.example.payment.model.VnpaySettings;
import com.example.payment.repository.PaymentOutboxRepository;
import com.example.payment.repository.PaymentTransactionRepository;
import com.example.payment.utils.PaymentDescriptionHelper;
import com.example.payment.utils.VnpaySignatureHelper;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import com.example.shared.persistence.record.payment.RecordOnlinePaymentReceipt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.ObjectMapper;

@Service
public class PaymentService {
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("5000.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000.00");
    private static final int PAYMENT_LIFETIME_MINUTES = 15;
    private static final String INCOMPLETE_STATUS = "01";
    private static final String PROCESSING_STATUS = "05";
    private static final String DEBITED_NOT_SETTLED_STATUS = "04";
    private static final String DEBITED_FRAUD_RESPONSE = "07";
    private static final DateTimeFormatter VNPAY_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> BANK_CODES = Set.of(
            "ANY", "VNPAYQR", "VNBANK", "INTCARD", "NCB", "SACOMBANK", "EXIMBANK", "MSBANK",
            "NAMABANK", "VNMART", "VIETINBANK", "VIETCOMBANK", "HDBANK", "DONGABANK", "TPBANK",
            "OJB", "BIDV", "TECHCOMBANK", "VPBANK", "AGRIBANK", "MBBANK", "ACB", "OCB", "IVB", "SHB");
    private static final AtomicLong LAST_TXN_REF = new AtomicLong();

    private final PaymentTransactionRepository transactions;
    private final PaymentOutboxRepository outbox;
    private final VnpaySettings settings;
    private final ObjectMapper objectMapper;

    public PaymentService(
            PaymentTransactionRepository transactions,
            PaymentOutboxRepository outbox,
            VnpaySettings settings,
            ObjectMapper objectMapper) {
        this.transactions = transactions;
        this.outbox = outbox;
        this.settings = settings;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PaymentUrlResult createPaymentUrl(
            UUID invoiceId,
            UUID accountId,
            BigDecimal amount,
            String description,
            String bankCode,
            String language,
            String ipAddress) {
        if (invoiceId == null || isEmpty(invoiceId)) throw new IllegalArgumentException("Invoice id is required.");
        if (accountId == null || isEmpty(accountId)) throw new IllegalArgumentException("Account id is required.");
        if (amount == null || amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Payment amount must be between 5000 and 1000000000 VND.");
        }
        // VND has no fractional unit. Send and persist whole-VND amounts because VNPay
        // settles vnp_Amount in whole VND even when a legacy invoice contains fractions.
        amount = amount.setScale(0, RoundingMode.HALF_UP);
        if (ipAddress == null || ipAddress.isBlank()) throw new IllegalArgumentException("Client ip address is required.");
        if (settings.tmnCode() == null || settings.tmnCode().isBlank()
                || settings.hashSecret() == null || settings.hashSecret().isBlank()
                || settings.callbackUrl() == null || settings.callbackUrl().isBlank()) {
            throw new IllegalStateException("VNPAY TmnCode, HashSecret and CallbackUrl must be configured.");
        }

        String orderInfo = PaymentDescriptionHelper.sanitize(description);
        if (orderInfo.isBlank()) orderInfo = "Thanh toan hoa don " + invoiceId;

        LocalDateTime nowUtc = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime expiresAt = nowUtc.plusMinutes(PAYMENT_LIFETIME_MINUTES);
        String txnRef = nextTxnRef();

        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("vnp_Version", defaultValue(settings.version(), "2.1.0"));
        parameters.put("vnp_Command", "pay");
        parameters.put("vnp_TmnCode", settings.tmnCode());
        parameters.put("vnp_Amount", amount.movePointRight(2).longValueExact() + "");
        parameters.put("vnp_CurrCode", "VND");
        parameters.put("vnp_TxnRef", txnRef);
        parameters.put("vnp_OrderInfo", orderInfo);
        parameters.put("vnp_OrderType", defaultValue(settings.orderType(), "other"));
        parameters.put("vnp_Locale", "English".equalsIgnoreCase(language) ? "en" : "vn");
        parameters.put("vnp_ReturnUrl", settings.callbackUrl());
        parameters.put("vnp_IpAddr", normalizeIpAddress(ipAddress));
        parameters.put("vnp_CreateDate", VNPAY_DATE.format(nowUtc.plusHours(7)));
        parameters.put("vnp_ExpireDate", VNPAY_DATE.format(expiresAt.plusHours(7)));
        String selectedBankCode = resolveBankCode(bankCode);
        // VNPay expects this field to be omitted when the customer should choose a bank
        // on the hosted checkout page. Sending the sentinel value "ANY" is not a bank code.
        if (!"ANY".equals(selectedBankCode)) {
            parameters.put("vnp_BankCode", selectedBankCode);
        }

        String unsignedQuery = VnpaySignatureHelper.canonicalQuery(parameters);
        String secureHash = VnpaySignatureHelper.sign(parameters, settings.hashSecret());
        String baseUrl = defaultValue(
                settings.baseUrl(), "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        String paymentUrl = baseUrl + "?" + unsignedQuery + "&vnp_SecureHash=" + secureHash;

        // Only record an attempt after the checkout URL was successfully assembled, matching the
        // .NET flow and avoiding orphaned Pending rows when VNPAY configuration/signing is invalid.
        PaymentTransactionModel transaction = new PaymentTransactionModel(
                invoiceId, accountId, amount, orderInfo, expiresAt);
        transaction.setPaymentTxnRef(txnRef);
        transaction = transactions.saveAndFlush(transaction);
        return new PaymentUrlResult(transaction, paymentUrl);
    }

    @Transactional
    public IpnResult processIpn(MultiValueMap<String, String> query) {
        String txnRef = query.getFirst("vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) return new IpnResult(1, "Order not found");

        PaymentTransactionModel transaction = transactions.findByPaymentTxnRef(txnRef).orElse(null);
        if (transaction == null) return new IpnResult(1, "Order not found");
        if (transaction.isFinalized() && transaction.getPaymentStatus() != EPaymentStatus.EXPIRED) {
            return new IpnResult(0, "Confirm Success");
        }
        if (!VnpaySignatureHelper.isValid(query, settings.hashSecret())) {
            return new IpnResult(97, "Invalid signature");
        }
        if (!isAmountMatching(query.getFirst("vnp_Amount"), transaction.getPaymentAmount())) {
            return new IpnResult(4, "Invalid amount");
        }
        BigDecimal settledAmount = amountFromVnp(query.getFirst("vnp_Amount"));

        PaymentSettlement settlement;
        try {
            settlement = classifySettlement(query, transaction);
        } catch (IllegalArgumentException ex) {
            return new IpnResult(99, "Unprocessed");
        }
        if (settlement == null) return new IpnResult(99, "Unprocessed");

        LocalDateTime nowUtc = LocalDateTime.now(ZoneOffset.UTC);
        int updated = transactions.settleByTxnRef(
                txnRef,
                settledAmount,
                settlement.status(),
                settlement.gatewayTransactionNumber(),
                settlement.bankCode(),
                settlement.bankTranNo(),
                settlement.responseCode(),
                settlement.transactionStatusCode(),
                settlement.cardType(),
                settlement.orderInfo(),
                settlement.payDate(),
                nowUtc,
                EPaymentStatus.PENDING,
                EPaymentStatus.EXPIRED,
                EPaymentStatus.SUCCEEDED);
        if (updated == 0) return new IpnResult(0, "Confirm Success");

        saveSettlementOutbox(transaction, settlement, settledAmount);
        return new IpnResult(0, "Confirm Success");
    }

    /**
     * Settles a verified browser return for sandbox environments where VNPay IPN may not reach
     * the local service. The return is never trusted without validating its signature and amount.
     */
    @Transactional
    public boolean processBrowserReturn(MultiValueMap<String, String> query) {
        if (query == null) return false;
        String txnRef = queryValue(query, "vnp_TxnRef");
        if (txnRef == null) return false;

        PaymentTransactionModel transaction = transactions.findByPaymentTxnRef(txnRef).orElse(null);
        if (transaction == null) return false;
        if (transaction.isFinalized() && transaction.getPaymentStatus() != EPaymentStatus.EXPIRED) {
            return transaction.isSucceeded();
        }
        String amountText = queryValue(query, "vnp_Amount");
        if (!VnpaySignatureHelper.isValid(query, settings.hashSecret())
                || !isAmountMatching(amountText, transaction.getPaymentAmount())) {
            return false;
        }
        BigDecimal settledAmount = amountFromVnp(amountText);

        String responseCode = queryValue(query, "vnp_ResponseCode");
        boolean succeeded = "00".equals(responseCode)
                && "00".equals(queryValue(query, "vnp_TransactionStatus"));
        LocalDateTime payDate = null;
        if (succeeded) {
            String payDateText = queryValue(query, "vnp_PayDate");
            payDate = parseBrowserReturnPayDate(payDateText);
        }

        String orderInfo = queryValue(query, "vnp_OrderInfo");
        PaymentSettlement settlement = new PaymentSettlement(
                succeeded ? EPaymentStatus.SUCCEEDED : EPaymentStatus.FAILED,
                queryValue(query, "vnp_TransactionNo"),
                queryValue(query, "vnp_BankCode"),
                queryValue(query, "vnp_BankTranNo"),
                responseCode,
                queryValue(query, "vnp_TransactionStatus"),
                queryValue(query, "vnp_CardType"),
                orderInfo == null ? transaction.getPaymentOrderInfo() : orderInfo,
                payDate);
        int updated = transactions.settleByTxnRef(
                txnRef,
                settledAmount,
                settlement.status(),
                settlement.gatewayTransactionNumber(),
                settlement.bankCode(),
                settlement.bankTranNo(),
                settlement.responseCode(),
                settlement.transactionStatusCode(),
                settlement.cardType(),
                settlement.orderInfo(),
                settlement.payDate(),
                LocalDateTime.now(ZoneOffset.UTC),
                EPaymentStatus.PENDING,
                EPaymentStatus.EXPIRED,
                EPaymentStatus.SUCCEEDED);
        if (updated == 0) {
            return transactions.findByPaymentTxnRef(txnRef)
                    .map(PaymentTransactionModel::isSucceeded)
                    .orElse(false);
        }

        saveSettlementOutbox(transaction, settlement, settledAmount);
        return succeeded;
    }
    @Transactional(readOnly = true)
    public PaymentTransactionModel getById(UUID paymentTransactionId) {
        return transactions.findById(paymentTransactionId).orElse(null);
    }

    @Transactional(readOnly = true)
    public PaymentTransactionModel getByTxnRef(String txnRef) {
        if (txnRef == null || txnRef.isBlank()) throw new IllegalArgumentException("Transaction reference is required.");
        return transactions.findByPaymentTxnRef(txnRef).orElse(null);
    }

    @Transactional(readOnly = true)
    public RecordOnlinePaymentReceipt getSuccessfulReceiptRecord(String txnRef) {
        PaymentTransactionModel transaction = getByTxnRef(txnRef);
        if (transaction == null || !transaction.isSucceeded()) return null;
        LocalDateTime paymentDate = transaction.getPaymentPayDate() == null
                ? transaction.getPaymentCreatedAt() : transaction.getPaymentPayDate();
        return new RecordOnlinePaymentReceipt(
                transaction.getPaymentInvoiceId(),
                transaction.getPaymentAccountId(),
                transaction.getPaymentAmount(),
                paymentDate.atOffset(ZoneOffset.UTC),
                transaction.getPaymentTxnRef(),
                transaction.getPaymentGatewayTransactionNumber(),
                transaction.getPaymentOrderInfo(),
                transaction.getPaymentBankCode());
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionModel> getByInvoiceId(UUID invoiceId) {
        if (isEmpty(invoiceId)) throw new IllegalArgumentException("Invoice id is required.");
        return transactions.findByPaymentInvoiceIdOrderByPaymentCreatedAtDesc(invoiceId);
    }

    @Transactional(readOnly = true)
    public PaymentTransactionModel getInvoicePaymentStatus(UUID invoiceId) {
        List<PaymentTransactionModel> items = getByInvoiceId(invoiceId);
        return items.stream().filter(PaymentTransactionModel::isSucceeded).findFirst()
                .orElse(items.isEmpty() ? null : items.get(0));
    }

    @Transactional(readOnly = true)
    public RecordBaseCursorPage<PaymentTransactionModel> getPage(UUID cursor, int pageSize) {
        validatePageSize(pageSize);
        List<PaymentTransactionModel> rows = cursor == null
                ? transactions.findAll(PageRequest.of(0, pageSize + 1,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "paymentTransactionId"))).getContent()
                : transactions.findByPaymentTransactionIdLessThan(
                        cursor, PageRequest.of(0, pageSize + 1,
                                org.springframework.data.domain.Sort.by(
                                        org.springframework.data.domain.Sort.Direction.DESC, "paymentTransactionId")));
        return toCursorPage(rows, pageSize);
    }

    @Transactional(readOnly = true)
    public RecordBaseCursorPage<PaymentTransactionModel> getPageByAccount(UUID cursor, int pageSize, UUID accountId) {
        validatePageSize(pageSize);
        if (isEmpty(accountId)) throw new IllegalArgumentException("Account id is required.");
        var pageable = PageRequest.of(0, pageSize + 1);
        List<PaymentTransactionModel> rows = cursor == null
                ? transactions.findByPaymentAccountIdOrderByPaymentTransactionIdDesc(accountId, pageable)
                : transactions.findByPaymentAccountIdAndPaymentTransactionIdLessThanOrderByPaymentTransactionIdDesc(
                        accountId, cursor, pageable);
        return toCursorPage(rows, pageSize);
    }

    @Transactional(readOnly = true)
    public RecordBaseCursorPage<PaymentTransactionModel> getPageByStatus(
            UUID cursor, int pageSize, EPaymentStatus status) {
        validatePageSize(pageSize);
        var pageable = PageRequest.of(0, pageSize + 1);
        List<PaymentTransactionModel> rows = cursor == null
                ? transactions.findByPaymentStatusOrderByPaymentTransactionIdDesc(status, pageable)
                : transactions.findByPaymentStatusAndPaymentTransactionIdLessThanOrderByPaymentTransactionIdDesc(
                        status, cursor, pageable);
        return toCursorPage(rows, pageSize);
    }

    @Transactional
    public int expireStalePending(LocalDateTime utcNow) {
        return transactions.expireStalePending(
                utcNow, LocalDateTime.now(ZoneOffset.UTC),
                EPaymentStatus.PENDING, EPaymentStatus.EXPIRED);
    }

    private static String queryValue(MultiValueMap<String, String> query, String key) {
        String value = query.getFirst(key);
        return value == null || value.isBlank() ? null : value;
    }

    private static LocalDateTime parseBrowserReturnPayDate(String payDateText) {
        if (payDateText == null) return LocalDateTime.now(ZoneOffset.UTC);
        try {
            return LocalDateTime.ofInstant(
                    LocalDateTime.parse(payDateText, VNPAY_DATE)
                            .atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(),
                    ZoneOffset.UTC);
        } catch (java.time.format.DateTimeParseException ex) {
            return LocalDateTime.now(ZoneOffset.UTC);
        }
    }
    private void saveSettlementOutbox(
            PaymentTransactionModel transaction, PaymentSettlement settlement, BigDecimal settledAmount) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("PaymentTransactionId", transaction.getPaymentTransactionId());
        event.put("PaymentInvoiceId", transaction.getPaymentInvoiceId());
        event.put("PaymentAccountId", transaction.getPaymentAccountId());
        event.put("PaymentAmount", settledAmount);
        // System.Text.Json serializes this enum as its numeric ordinal in the .NET outbox.
        event.put("Status", settlement.status().ordinal());
        event.put("PayDate", settlement.payDate() == null
                ? null : settlement.payDate().atOffset(ZoneOffset.UTC));
        event.put("GatewayTransactionNumber", settlement.gatewayTransactionNumber());
        event.put("BankCode", settlement.bankCode());
        event.put("OrderInfo", settlement.orderInfo());
        outbox.save(new PaymentOutboxModel(
                transaction.getPaymentTransactionId(),
                transaction.getPaymentInvoiceId(),
                "Payment" + settlement.status().value(),
                objectMapper.writeValueAsString(event)));
    }
    private PaymentSettlement classifySettlement(
            MultiValueMap<String, String> query, PaymentTransactionModel transaction) {
        String responseCode = query.getFirst("vnp_ResponseCode");
        String transactionStatusCode = query.getFirst("vnp_TransactionStatus");
        if (responseCode == null || transactionStatusCode == null || query.getFirst("vnp_BankCode") == null) {
            throw new IllegalArgumentException("VNPAY callback is missing required result fields.");
        }
        if (INCOMPLETE_STATUS.equals(transactionStatusCode)
                || PROCESSING_STATUS.equals(transactionStatusCode)) return null;

        EPaymentStatus status;
        if ("00".equals(responseCode) && "00".equals(transactionStatusCode)) {
            status = EPaymentStatus.SUCCEEDED;
        } else if (DEBITED_FRAUD_RESPONSE.equals(responseCode)
                || DEBITED_NOT_SETTLED_STATUS.equals(transactionStatusCode)) {
            status = EPaymentStatus.NEEDS_REVIEW;
        } else {
            status = EPaymentStatus.FAILED;
        }

        String orderInfo = query.getFirst("vnp_OrderInfo");
        String payDateText = query.getFirst("vnp_PayDate");
        LocalDateTime payDate = status == EPaymentStatus.SUCCEEDED && payDateText != null
                ? LocalDateTime.ofInstant(
                        LocalDateTime.parse(payDateText, VNPAY_DATE)
                                .atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(),
                        ZoneOffset.UTC)
                : null;
        return new PaymentSettlement(
                status,
                query.getFirst("vnp_TransactionNo"),
                query.getFirst("vnp_BankCode"),
                query.getFirst("vnp_BankTranNo"),
                responseCode,
                transactionStatusCode,
                query.getFirst("vnp_CardType"),
                orderInfo == null ? transaction.getPaymentOrderInfo() : orderInfo,
                payDate);
    }

    private static boolean isAmountMatching(String amountText, BigDecimal paymentAmount) {
        if (amountText == null) return false;
        try {
            // Legacy attempts can contain fractional VND, although VNPay returns whole VND.
            // Accept only a sub-VND difference and persist the actual amount from VNPay.
            return new BigDecimal(amountText).movePointLeft(2)
                    .subtract(paymentAmount).abs().compareTo(BigDecimal.ONE) < 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static BigDecimal amountFromVnp(String amountText) {
        return new BigDecimal(amountText).movePointLeft(2);
    }

    private static String nextTxnRef() {
        long candidate = System.currentTimeMillis() * 1_000L + Math.floorMod(System.nanoTime(), 1_000L);
        return Long.toString(LAST_TXN_REF.updateAndGet(previous -> Math.max(candidate, previous + 1)));
    }

    private static String resolveBankCode(String bankCode) {
        if (bankCode == null || bankCode.isBlank()) return "ANY";
        String normalized = bankCode.trim().toUpperCase(java.util.Locale.ROOT);
        return BANK_CODES.contains(normalized) ? normalized : "ANY";
    }

    private static String normalizeIpAddress(String ipAddress) {
        String value = ipAddress.trim();
        return value.regionMatches(true, 0, "::ffff:", 0, 7) ? value.substring(7) : value;
    }

    private static String defaultValue(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static boolean isEmpty(UUID value) {
        return value == null || new UUID(0, 0).equals(value);
    }

    private static void validatePageSize(int pageSize) {
        if (pageSize < 1) throw new IllegalArgumentException("Page size must be greater than zero.");
    }

    private static RecordBaseCursorPage<PaymentTransactionModel> toCursorPage(
            List<PaymentTransactionModel> rows, int pageSize) {
        boolean hasMore = rows.size() > pageSize;
        List<PaymentTransactionModel> items = new ArrayList<>(
                rows.subList(0, Math.min(pageSize, rows.size())));
        UUID nextCursor = hasMore ? items.get(items.size() - 1).getPaymentTransactionId() : null;
        return new RecordBaseCursorPage<>(items, nextCursor, hasMore);
    }
}
