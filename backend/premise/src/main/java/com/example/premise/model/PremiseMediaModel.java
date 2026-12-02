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
@Table(name = "premise_media")
public class PremiseMediaModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "premise_media_id", nullable = false, updatable = false)
    private Integer premiseMediaId;

    @Column(name = "premise_media_premise_id", nullable = false)
    private UUID premiseMediaPremiseId;

    @Column(name = "premise_media_image_url", nullable = false, columnDefinition = "longtext")
    private String premiseMediaImageUrl;

    @Column(name = "premise_media_created_at", nullable = false, updatable = false)
    private LocalDateTime premiseMediaCreatedAt;

    @Column(name = "premise_media_updated_at", nullable = false)
    private LocalDateTime premiseMediaUpdatedAt;

    protected PremiseMediaModel() {
    }

    public PremiseMediaModel(UUID premiseId, String imageUrl) {
        premiseMediaPremiseId = premiseId;
        premiseMediaImageUrl = imageUrl;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        premiseMediaCreatedAt = now;
        premiseMediaUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        premiseMediaUpdatedAt = LocalDateTime.now();
    }

    public Integer getPremiseMediaId() {
        return premiseMediaId;
    }

    public UUID getPremiseMediaPremiseId() {
        return premiseMediaPremiseId;
    }

    public String getPremiseMediaImageUrl() {
        return premiseMediaImageUrl;
    }

    public LocalDateTime getPremiseMediaCreatedAt() {
        return premiseMediaCreatedAt;
    }

    public LocalDateTime getPremiseMediaUpdatedAt() {
        return premiseMediaUpdatedAt;
    }

    public void setPremiseMediaImageUrl(String imageUrl) {
        premiseMediaImageUrl = imageUrl;
    }
}
