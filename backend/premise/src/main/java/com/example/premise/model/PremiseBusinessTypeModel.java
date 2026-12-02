package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "premise_business_type")
public class PremiseBusinessTypeModel {
    @EmbeddedId
    private PremiseBusinessTypeId id;

    @Column(name = "pre_bt_asigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    protected PremiseBusinessTypeModel() {
    }

    public PremiseBusinessTypeModel(PremiseBusinessTypeId id) {
        this.id = id;
    }

    @PrePersist
    void onCreate() {
        assignedAt = LocalDateTime.now();
    }

    public PremiseBusinessTypeId getId() {
        return id;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }
}
