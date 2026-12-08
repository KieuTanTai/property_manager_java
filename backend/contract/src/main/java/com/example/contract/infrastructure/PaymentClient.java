package com.example.contract.infrastructure;

import com.example.shared.persistence.record.payment.RecordOnlinePaymentReceipt;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class PaymentClient {
    private final RestClient client;
    private final String internalApiKey;

    public PaymentClient(
            RestClient.Builder builder,
            @Value("${module-urls.payment:http://localhost:5144}") String paymentUrl,
            @Value("${internal-api.key:}") String internalApiKey) {
        this.client = builder.baseUrl(paymentUrl).build();
        this.internalApiKey = internalApiKey;
    }

    public String createPaymentUrl(UUID invoiceId, UUID accountId, BigDecimal amount, String clientIpAddress) {
        requireInternalKey();
        try {
            CreatePaymentResponse response = client.post()
                    .uri("/api/payment/create-url")
                    .header("X-Internal-Api-Key", internalApiKey)
                    .header("X-Forwarded-For", clientIpAddress)
                    .body(new CreatePaymentRequest(invoiceId, accountId, amount,
                            "Thanh toan hoa don " + invoiceId, null, null))
                    .retrieve()
                    .body(CreatePaymentResponse.class);
            if (response == null || response.paymentUrl() == null || response.paymentUrl().isBlank()) {
                throw new IllegalStateException("Payment returned an empty create-url response.");
            }
            return response.paymentUrl();
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException("Payment could not create a checkout URL.", ex);
        }
    }

    public RecordOnlinePaymentReceipt getSuccessfulReceipt(String txnRef) {
        requireInternalKey();
        try {
            return client.get()
                    .uri("/api/payment/receipt/by-txn-ref/{txnRef}", txnRef)
                    .header("X-Internal-Api-Key", internalApiKey)
                    .retrieve()
                    .body(RecordOnlinePaymentReceipt.class);
        } catch (HttpClientErrorException.Conflict ex) {
            return null;
        } catch (HttpClientErrorException.UnprocessableEntity ex) {
            throw new IllegalStateException("VNPay confirmed that the payment did not succeed.", ex);
        } catch (RestClientResponseException ex) {
            throw new IllegalStateException("Payment receipt lookup failed.", ex);
        }
    }

    private void requireInternalKey() {
        if (internalApiKey == null || internalApiKey.isBlank()) {
            throw new IllegalStateException("Configure internal-api.key for Payment integration.");
        }
    }

    private record CreatePaymentRequest(
            UUID invoiceId,
            UUID accountId,
            BigDecimal amount,
            String description,
            String bankCode,
            String language) {
    }

    private record CreatePaymentResponse(UUID invoiceId, String paymentUrl) {
    }
}
