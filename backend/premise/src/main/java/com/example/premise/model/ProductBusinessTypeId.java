package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ProductBusinessTypeId implements Serializable {
    @Column(name = "pbt_product_id", nullable = false)
    private UUID productId;

    @Column(name = "pbt_business_type_id", nullable = false)
    private UUID businessTypeId;

    protected ProductBusinessTypeId() {
    }

    public ProductBusinessTypeId(UUID productId, UUID businessTypeId) {
        this.productId = productId;
        this.businessTypeId = businessTypeId;
    }

    public UUID getProductId() {
        return productId;
    }

    public UUID getBusinessTypeId() {
        return businessTypeId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProductBusinessTypeId that)) {
            return false;
        }
        return Objects.equals(productId, that.productId)
                && Objects.equals(businessTypeId, that.businessTypeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, businessTypeId);
    }
}
