package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "contract_violation")
public class ContractViolationModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "contract_violation_id")
    private UUID violationId;
    @Column(name = "contract_id", nullable = false)
    private UUID contractId;
    @Column(name = "violation_content", nullable = false, length = 150)
    private String violationContent;
    @Column(name = "violation_penalty_amount", precision = 18, scale = 2)
    private BigDecimal violationPenaltyAmount;
    @Column(name = "violation_date", insertable = false, updatable = false)
    private LocalDateTime violationDate;
    @Column(name = "violation_due_date", insertable = false, updatable = false)
    private LocalDateTime violationDueDate;
    @Column(name = "violation_is_resolved", nullable = false)
    private boolean violationIsResolved;

    protected ContractViolationModel() {
    }

    public ContractViolationModel(UUID contractId, String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due) {
        this.contractId = contractId;
        violationContent = content;
        violationPenaltyAmount = penalty;
        violationDate = date;
        violationDueDate = due;
    }

    public UUID getViolationId() {
        return violationId;
    }

    public UUID getContractId() {
        return contractId;
    }

    public String getViolationContent() {
        return violationContent;
    }

    public BigDecimal getViolationPenaltyAmount() {
        return violationPenaltyAmount;
    }

    public LocalDateTime getViolationDate() {
        return violationDate;
    }

    public LocalDateTime getViolationDueDate() {
        return violationDueDate;
    }

    public boolean isViolationIsResolved() {
        return violationIsResolved;
    }

    public void update(UUID contractId, String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due, boolean resolved) {
        this.contractId = contractId;
        violationContent = content;
        violationPenaltyAmount = penalty;
        violationDate = date;
        violationDueDate = due;
        violationIsResolved = resolved;
    }
}
