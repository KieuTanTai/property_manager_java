package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "regulation")
public class RegulationModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "regulation_id")
    private UUID regulationId;
    @Column(name = "regulation_name", nullable = false, length = 50)
    private String regulationName;
    @Column(name = "regulation_description", length = 255)
    private String regulationDescription;
    @Column(name = "regulation_fine_amount", precision = 18, scale = 2)
    private BigDecimal regulationFineAmount;
    @Column(name = "regulation_is_active", nullable = false)
    private boolean regulationIsActive = true;
    @Column(name = "regulation_created_at", insertable = false, updatable = false)
    private LocalDateTime regulationCreatedAt;
    @Column(name = "regulation_updated_at", insertable = false, updatable = false)
    private LocalDateTime regulationUpdatedAt;

    protected RegulationModel() {
    }

    public RegulationModel(String name, String description, BigDecimal fine, boolean active) {
        regulationName = name;
        regulationDescription = description;
        regulationFineAmount = fine;
        regulationIsActive = active;
    }

    public UUID getRegulationId() {
        return regulationId;
    }

    public String getRegulationName() {
        return regulationName;
    }

    public String getRegulationDescription() {
        return regulationDescription;
    }

    public BigDecimal getRegulationFineAmount() {
        return regulationFineAmount;
    }

    public boolean isRegulationIsActive() {
        return regulationIsActive;
    }

    public LocalDateTime getRegulationCreatedAt() {
        return regulationCreatedAt;
    }

    public LocalDateTime getRegulationUpdatedAt() {
        return regulationUpdatedAt;
    }

    public void update(String name, String description, BigDecimal fine, boolean active) {
        regulationName = name;
        regulationDescription = description;
        regulationFineAmount = fine;
        regulationIsActive = active;
    }

    public void deactivate() {
        regulationIsActive = false;
    }
}
