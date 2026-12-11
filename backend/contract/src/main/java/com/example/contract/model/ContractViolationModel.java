package com.example.contract.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "contract_violation")
public class ContractViolationModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "contract_violation_id")
    private UUID violationId;
    @Column(name = "contract_id", nullable = false)
    private UUID contractId;
    @Column(name = "violation_content", nullable = false, length = 1000)
    private String violationContent;
    @Column(name = "violation_penalty_amount", precision = 18, scale = 2)
    private BigDecimal violationPenaltyAmount;
    @Column(name = "violation_date", nullable = false)
    private LocalDateTime violationDate;
    @Column(name = "violation_due_date", nullable = false)
    private LocalDateTime violationDueDate;
    @Setter
    @Column(name = "violation_is_resolved", nullable = false)
    private boolean violationIsResolved;
    @Column(name = "violation_is_deleted", nullable = false)
    private boolean violationIsDeleted;

    protected ContractViolationModel() {
    }

    public ContractViolationModel(UUID contractId, String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due) {
        this.contractId = contractId;
        violationContent = content;
        violationPenaltyAmount = penalty;
        violationDate = date;
        violationDueDate = due;
    }

    public void markDeleted() { violationIsDeleted = true; }

    public void update(String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due) {
        violationContent = content;
        violationPenaltyAmount = penalty == null ? null : penalty.setScale(2, RoundingMode.HALF_UP);
        violationDate = date;
        violationDueDate = due;
    }
}
