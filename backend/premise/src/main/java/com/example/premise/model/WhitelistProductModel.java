package com.example.premise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "whitelist_product")
public class WhitelistProductModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "whitelist_product_id", nullable = false, updatable = false)
    private UUID whitelistProductId;

    @Column(name = "whitelist_product_name", nullable = false, length = 100)
    private String whitelistProductName;

    @Column(name = "whitelist_product_description", length = 255)
    private String whitelistProductDescription;

    @Column(name = "is_deleted", nullable = false)
    private boolean whitelistProductIsDeleted;

    @Column(name = "whitelist_product_created_at", nullable = false, updatable = false)
    private LocalDateTime whitelistProductCreatedAt;

    @Column(name = "whitelist_product_updated_at", nullable = false)
    private LocalDateTime whitelistProductUpdatedAt;

    protected WhitelistProductModel() {
    }

    public WhitelistProductModel(String name, String description) {
        whitelistProductName = name;
        whitelistProductDescription = description;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        whitelistProductCreatedAt = now;
        whitelistProductUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        whitelistProductUpdatedAt = LocalDateTime.now();
    }

    public UUID getWhitelistProductId() {
        return whitelistProductId;
    }

    public String getWhitelistProductName() {
        return whitelistProductName;
    }

    public String getWhitelistProductDescription() {
        return whitelistProductDescription;
    }

    public LocalDateTime getWhitelistProductCreatedAt() {
        return whitelistProductCreatedAt;
    }

    public LocalDateTime getWhitelistProductUpdatedAt() {
        return whitelistProductUpdatedAt;
    }

    public void update(String name, String description) {
        whitelistProductName = name;
        whitelistProductDescription = description;
    }

    public void markDeleted() {
        whitelistProductIsDeleted = true;
    }
}
