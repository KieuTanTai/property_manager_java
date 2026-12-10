package com.example.payment.repository;

import com.example.payment.model.EPaymentStatus;
import com.example.payment.model.PaymentSettlement;
import com.example.payment.model.PaymentTransactionModel;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransactionModel, UUID> {
    Optional<PaymentTransactionModel> findByPaymentTxnRef(String txnRef);

    List<PaymentTransactionModel> findByPaymentInvoiceIdOrderByPaymentCreatedAtDesc(UUID invoiceId);

    List<PaymentTransactionModel> findByPaymentTransactionIdLessThan(UUID cursor, Pageable pageable);

    List<PaymentTransactionModel> findByPaymentAccountIdOrderByPaymentTransactionIdDesc(
            UUID accountId, Pageable pageable);

    List<PaymentTransactionModel> findByPaymentAccountIdAndPaymentTransactionIdLessThanOrderByPaymentTransactionIdDesc(
            UUID accountId, UUID cursor, Pageable pageable);

    List<PaymentTransactionModel> findByPaymentStatusOrderByPaymentTransactionIdDesc(
            EPaymentStatus status, Pageable pageable);

    List<PaymentTransactionModel> findByPaymentStatusAndPaymentTransactionIdLessThanOrderByPaymentTransactionIdDesc(
            EPaymentStatus status, UUID cursor, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update PaymentTransactionModel payment
            set payment.paymentStatus = :status,
                payment.paymentAmount = :settledAmount,
                payment.paymentGatewayTransactionNumber = :gatewayTransactionNumber,
                payment.paymentBankCode = :bankCode,
                payment.paymentBankTranNo = :bankTranNo,
                payment.paymentResponseCode = :responseCode,
                payment.paymentTransactionStatusCode = :transactionStatusCode,
                payment.paymentCardType = :cardType,
                payment.paymentOrderInfo = :orderInfo,
                payment.paymentPayDate = :payDate,
                payment.paymentUpdatedAt = :updatedAt
            where payment.paymentTxnRef = :txnRef
              and (payment.paymentStatus = :pending
                   or (payment.paymentStatus = :expired and :status = :succeeded))
            """)
    int settleByTxnRef(
            @Param("txnRef") String txnRef,
            @Param("settledAmount") java.math.BigDecimal settledAmount,
            @Param("status") EPaymentStatus status,
            @Param("gatewayTransactionNumber") String gatewayTransactionNumber,
            @Param("bankCode") String bankCode,
            @Param("bankTranNo") String bankTranNo,
            @Param("responseCode") String responseCode,
            @Param("transactionStatusCode") String transactionStatusCode,
            @Param("cardType") String cardType,
            @Param("orderInfo") String orderInfo,
            @Param("payDate") LocalDateTime payDate,
            @Param("updatedAt") LocalDateTime updatedAt,
            @Param("pending") EPaymentStatus pending,
            @Param("expired") EPaymentStatus expired,
            @Param("succeeded") EPaymentStatus succeeded);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update PaymentTransactionModel payment
            set payment.paymentStatus = :expired,
                payment.paymentUpdatedAt = :updatedAt
            where payment.paymentStatus = :pending
              and payment.paymentExpiresAt < :utcNow
            """)
    int expireStalePending(
            @Param("utcNow") LocalDateTime utcNow,
            @Param("updatedAt") LocalDateTime updatedAt,
            @Param("pending") EPaymentStatus pending,
            @Param("expired") EPaymentStatus expired);
}
