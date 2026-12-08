package com.example.payment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "monthly_invoice")
public class PaymentInvoiceReference {
    @Id
    @Column(name = "invoice_id")
    private UUID invoiceId;

    protected PaymentInvoiceReference() {
    }
}
