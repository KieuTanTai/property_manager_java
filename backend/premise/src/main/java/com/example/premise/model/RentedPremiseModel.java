package com.example.premise.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "rented_premise")
public class RentedPremiseModel {
    @EmbeddedId
    private RentedPremiseId id;

    protected RentedPremiseModel() {
    }

    public RentedPremiseId getId() {
        return id;
    }
}
