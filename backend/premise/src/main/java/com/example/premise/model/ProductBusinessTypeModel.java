package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_business_type")
public class ProductBusinessTypeModel {
    @EmbeddedId
    private ProductBusinessTypeId id;

    @Column(name = "pbt_assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    protected ProductBusinessTypeModel() {
    }

    public ProductBusinessTypeModel(ProductBusinessTypeId id) {
        this.id = id;
    }

    @PrePersist
    void onCreate() {
        assignedAt = LocalDateTime.now();
    }

    public ProductBusinessTypeId getId() {
        return id;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }
}
