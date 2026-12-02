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
@Table(name = "location")
public class LocationModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "location_id", nullable = false, updatable = false)
    private UUID locationId;

    @Column(name = "location_address", nullable = false, length = 255)
    private String locationAddress;

    @Column(name = "location_created_at", nullable = false, updatable = false)
    private LocalDateTime locationCreatedAt;

    @Column(name = "location_updated_at", nullable = false)
    private LocalDateTime locationUpdatedAt;

    @Column(name = "is_deleted", nullable = false)
    private boolean locationIsDeleted;

    protected LocationModel() {
    }

    public LocationModel(String locationAddress) {
        this.locationAddress = locationAddress;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        locationCreatedAt = now;
        locationUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        locationUpdatedAt = LocalDateTime.now();
    }

    public UUID getLocationId() {
        return locationId;
    }

    public String getLocationAddress() {
        return locationAddress;
    }

    public void setLocationAddress(String locationAddress) {
        this.locationAddress = locationAddress;
    }

    public LocalDateTime getLocationCreatedAt() {
        return locationCreatedAt;
    }

    public LocalDateTime getLocationUpdatedAt() {
        return locationUpdatedAt;
    }

    public boolean isLocationIsDeleted() {
        return locationIsDeleted;
    }

    public void markDeleted() {
        locationIsDeleted = true;
    }
}
