package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class RentedPremiseId implements Serializable {
    @Column(name = "rented_premise_contract_id", nullable = false)
    private UUID contractId;

    @Column(name = "rented_premise_premise_id", nullable = false)
    private UUID premiseId;

    protected RentedPremiseId() {
    }

    public RentedPremiseId(UUID contractId, UUID premiseId) {
        this.contractId = contractId;
        this.premiseId = premiseId;
    }

    public UUID getContractId() {
        return contractId;
    }

    public UUID getPremiseId() {
        return premiseId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RentedPremiseId that)) {
            return false;
        }
        return Objects.equals(contractId, that.contractId)
                && Objects.equals(premiseId, that.premiseId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contractId, premiseId);
    }
}
