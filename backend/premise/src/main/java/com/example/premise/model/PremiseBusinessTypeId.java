package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class PremiseBusinessTypeId implements Serializable {
    @Column(name = "pre_bt_premise_id", nullable = false)
    private UUID premiseId;

    @Column(name = "pre_bt_business_type_id", nullable = false)
    private UUID businessTypeId;

    protected PremiseBusinessTypeId() {
    }

    public PremiseBusinessTypeId(UUID premiseId, UUID businessTypeId) {
        this.premiseId = premiseId;
        this.businessTypeId = businessTypeId;
    }

    public UUID getPremiseId() {
        return premiseId;
    }

    public UUID getBusinessTypeId() {
        return businessTypeId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PremiseBusinessTypeId that)) {
            return false;
        }
        return Objects.equals(premiseId, that.premiseId)
                && Objects.equals(businessTypeId, that.businessTypeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(premiseId, businessTypeId);
    }
}
