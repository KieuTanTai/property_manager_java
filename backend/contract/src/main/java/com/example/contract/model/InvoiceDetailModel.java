package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "invoice_detail")
public class InvoiceDetailModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "invoice_detail_id")
    private Integer invoiceDetailId;
    @Column(name = "invoice_detail_invoice_id", nullable = false)
    private UUID invoiceDetailInvoiceId;
    @Column(name = "invoice_detail_premise_id", nullable = false)
    private UUID invoiceDetailPremiseId;
    @Column(name = "invoice_detail_rental_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal invoiceDetailRentalPrice = BigDecimal.ZERO;
    @Column(name = "invoice_detail_electricity_fee", nullable = false, precision = 18, scale = 2)
    private BigDecimal invoiceDetailElectricityFee = BigDecimal.ZERO;
    @Column(name = "invoice_detail_water_fee", nullable = false, precision = 18, scale = 2)
    private BigDecimal invoiceDetailWaterFee = BigDecimal.ZERO;
    @Column(name = "invoice_detail_garbage_fee", nullable = false, precision = 18, scale = 2)
    private BigDecimal invoiceDetailGarbageFee = BigDecimal.ZERO;
    @Column(name = "invoice_detail_total_amount", insertable = false, updatable = false, precision = 18, scale = 2)
    private BigDecimal invoiceDetailTotalAmount;

    protected InvoiceDetailModel() {
    }

    public InvoiceDetailModel(UUID invoice, UUID premise, BigDecimal rent, BigDecimal electricity, BigDecimal water, BigDecimal garbage) {
        invoiceDetailInvoiceId = invoice;
        invoiceDetailPremiseId = premise;
        invoiceDetailRentalPrice = nvl(rent);
        invoiceDetailElectricityFee = nvl(electricity);
        invoiceDetailWaterFee = nvl(water);
        invoiceDetailGarbageFee = nvl(garbage);
    }

    public InvoiceDetailModel(Integer id, UUID invoice, UUID premise, BigDecimal rent, BigDecimal electricity, BigDecimal water, BigDecimal garbage) {
        this(invoice,premise,rent,electricity,water,garbage);
        this.invoiceDetailId=id;
    }

    private static BigDecimal nvl(BigDecimal x) {
        return x == null ? BigDecimal.ZERO : x;
    }

    public Integer getInvoiceDetailId() {
        return invoiceDetailId;
    }

    public UUID getInvoiceDetailInvoiceId() {
        return invoiceDetailInvoiceId;
    }

    public UUID getInvoiceDetailPremiseId() {
        return invoiceDetailPremiseId;
    }

    public BigDecimal getInvoiceDetailRentalPrice() {
        return invoiceDetailRentalPrice;
    }

    public BigDecimal getInvoiceDetailElectricityFee() {
        return invoiceDetailElectricityFee;
    }

    public BigDecimal getInvoiceDetailWaterFee() {
        return invoiceDetailWaterFee;
    }

    public BigDecimal getInvoiceDetailGarbageFee() {
        return invoiceDetailGarbageFee;
    }

    public BigDecimal getInvoiceDetailTotalAmount() {
        return invoiceDetailTotalAmount;
    }

    public void updateFees(UUID premise,BigDecimal rent,BigDecimal electricity,BigDecimal water,BigDecimal garbage){invoiceDetailPremiseId=premise;invoiceDetailRentalPrice=nvl(rent);invoiceDetailElectricityFee=nvl(electricity);invoiceDetailWaterFee=nvl(water);invoiceDetailGarbageFee=nvl(garbage);}
}