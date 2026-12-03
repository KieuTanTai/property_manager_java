package com.example.premise.model;

import com.example.shared.enums.EPremiseStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "premise")
public class PremiseModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "premise_id", nullable = false, updatable = false)
    private UUID premiseId;

    @Column(name = "premise_name", nullable = false, length = 50)
    private String premiseName;

    @Column(name = "premise_base_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal premiseBasePrice = BigDecimal.ZERO;

    @Column(name = "premise_location_id", nullable = false)
    private UUID premiseLocationId;

    @Convert(converter = PremiseStatusConverter.class)
    @Column(name = "premise_status", nullable = false, length = 20)
    private EPremiseStatus premiseStatus = EPremiseStatus.AVAILABLE;

    @Column(name = "premise_position", nullable = false)
    private int premisePosition;

    @Column(name = "premise_floor", nullable = false)
    private int premiseFloor;

    @Column(name = "premise_area", nullable = false, length = 10)
    private String premiseArea;

    @Column(name = "premise_description", length = 100)
    private String premiseDescription;

    @Column(name = "premise_created_at", nullable = false, updatable = false)
    private LocalDateTime premiseCreatedAt;

    @Column(name = "premise_updated_at", nullable = false)
    private LocalDateTime premiseUpdatedAt;

    protected PremiseModel() {
    }

    public PremiseModel(String name, UUID locationId, EPremiseStatus status, int position, int floor,
            String area, String description) {
        this(name, locationId, status, position, floor, area, description, BigDecimal.ZERO);
    }

    public PremiseModel(String name, UUID locationId, EPremiseStatus status, int position, int floor,
            String area, String description, BigDecimal basePrice) {
        premiseName = name;
        premiseBasePrice = basePrice;
        premiseLocationId = locationId;
        premiseStatus = status;
        premisePosition = position;
        premiseFloor = floor;
        premiseArea = area;
        premiseDescription = description;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        premiseCreatedAt = now;
        premiseUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        premiseUpdatedAt = LocalDateTime.now();
    }

    public UUID getPremiseId() {
        return premiseId;
    }

    public String getPremiseName() {
        return premiseName;
    }

    public BigDecimal getPremiseBasePrice() {
        return premiseBasePrice;
    }

    public UUID getPremiseLocationId() {
        return premiseLocationId;
    }

    public EPremiseStatus getPremiseStatus() {
        return premiseStatus;
    }

    public int getPremisePosition() {
        return premisePosition;
    }

    public int getPremiseFloor() {
        return premiseFloor;
    }

    public String getPremiseArea() {
        return premiseArea;
    }

    public String getPremiseDescription() {
        return premiseDescription;
    }

    public LocalDateTime getPremiseCreatedAt() {
        return premiseCreatedAt;
    }

    public LocalDateTime getPremiseUpdatedAt() {
        return premiseUpdatedAt;
    }

    public void update(String name, UUID locationId, EPremiseStatus status, int position, int floor,
            String area, String description) {
        update(name, locationId, status, position, floor, area, description, premiseBasePrice);
    }

    public void update(String name, UUID locationId, EPremiseStatus status, int position, int floor,
            String area, String description, BigDecimal basePrice) {
        premiseName = name;
        premiseBasePrice = basePrice;
        premiseLocationId = locationId;
        premiseStatus = status;
        premisePosition = position;
        premiseFloor = floor;
        premiseArea = area;
        premiseDescription = description;
    }

    public void setPremiseStatus(EPremiseStatus status) {
        premiseStatus = status;
    }
}
