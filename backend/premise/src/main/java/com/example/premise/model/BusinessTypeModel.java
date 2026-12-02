package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "business_type", uniqueConstraints = @UniqueConstraint(
        name = "idx_business_type_name", columnNames = "business_type_name"))
public class BusinessTypeModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "business_type_id", nullable = false, updatable = false)
    private UUID businessTypeId;

    @Column(name = "business_type_name", nullable = false, length = 50)
    private String businessTypeName;

    @Column(name = "business_type_description", length = 255)
    private String businessTypeDescription;

    @Column(name = "business_type_is_active", nullable = false)
    private boolean businessTypeIsActive = true;

    @Column(name = "business_type_created_at", nullable = false, updatable = false)
    private LocalDateTime businessTypeCreatedAt;

    @Column(name = "business_type_updated_at", nullable = false)
    private LocalDateTime businessTypeUpdatedAt;

    protected BusinessTypeModel() {
    }

    public BusinessTypeModel(String name, String description, boolean active) {
        businessTypeName = name;
        businessTypeDescription = description;
        businessTypeIsActive = active;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        businessTypeCreatedAt = now;
        businessTypeUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        businessTypeUpdatedAt = LocalDateTime.now();
    }

    public UUID getBusinessTypeId() {
        return businessTypeId;
    }

    public String getBusinessTypeName() {
        return businessTypeName;
    }

    public String getBusinessTypeDescription() {
        return businessTypeDescription;
    }

    public boolean isBusinessTypeIsActive() {
        return businessTypeIsActive;
    }

    public LocalDateTime getBusinessTypeCreatedAt() {
        return businessTypeCreatedAt;
    }

    public LocalDateTime getBusinessTypeUpdatedAt() {
        return businessTypeUpdatedAt;
    }

    public void update(String name, String description, boolean active) {
        businessTypeName = name;
        businessTypeDescription = description;
        businessTypeIsActive = active;
    }

    public void setBusinessTypeIsActive(boolean active) {
        businessTypeIsActive = active;
    }
}
