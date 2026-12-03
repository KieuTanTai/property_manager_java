package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "contract")
public class ContractModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "contract_id")
    private UUID contractId;
    @Column(name = "contract_account_id", nullable = false)
    private UUID contractAccountId;
    @Column(name = "contract_deposit", nullable = false, precision = 18, scale = 2)
    private BigDecimal contractDeposit;
    @Column(name = "contract_rental_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal contractRentalPrice;
    @Column(name = "contract_premise_return_date", nullable = false)
    private LocalDateTime contractPremiseReturnDate;
    @Convert(converter = ContractStatusConverter.class)
    @Column(name = "contract_status", nullable = false, length = 20)
    private EContractStatus contractStatus = EContractStatus.PENDING_APPROVAL;
    @Column(name = "contract_termination_date")
    private LocalDateTime contractTerminationDate;
    @Column(name = "contract_created_at", insertable = false, updatable = false)
    private LocalDateTime contractCreatedAt;
    @Column(name = "contract_updated_at", insertable = false, updatable = false)
    private LocalDateTime contractUpdatedAt;
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "contract_id", referencedColumnName = "contract_id", insertable = false, updatable = false)
    private Set<ContractViolationModel> contractViolations = new LinkedHashSet<>();
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_contract_id", referencedColumnName = "contract_id", insertable = false, updatable = false)
    private Set<MonthlyInvoiceModel> contractInvoices = new LinkedHashSet<>();
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "contract_regulation", joinColumns = @JoinColumn(name = "contract_id"), inverseJoinColumns = @JoinColumn(name = "regulation_id"))
    private Set<RegulationModel> contractRegulations = new LinkedHashSet<>();

    protected ContractModel() {
    }

    public ContractModel(UUID accountId, BigDecimal deposit, BigDecimal rentalPrice, LocalDateTime returnDate) {
        contractAccountId = accountId;
        contractDeposit = deposit;
        contractRentalPrice = rentalPrice;
        contractPremiseReturnDate = returnDate;
    }

    public UUID getContractId() {
        return contractId;
    }

    public UUID getContractAccountId() {
        return contractAccountId;
    }

    public BigDecimal getContractDeposit() {
        return contractDeposit;
    }

    public BigDecimal getContractRentalPrice() {
        return contractRentalPrice;
    }

    public LocalDateTime getContractPremiseReturnDate() {
        return contractPremiseReturnDate;
    }

    public EContractStatus getContractStatus() {
        return contractStatus;
    }

    public LocalDateTime getContractTerminationDate() {
        return contractTerminationDate;
    }

    public LocalDateTime getContractCreatedAt() {
        return contractCreatedAt;
    }

    public LocalDateTime getContractUpdatedAt() {
        return contractUpdatedAt;
    }

    public Set<ContractViolationModel> getContractViolations() {
        return contractViolations;
    }

    public Set<MonthlyInvoiceModel> getContractInvoices() {
        return contractInvoices;
    }

    public Set<RegulationModel> getContractRegulations() {
        return contractRegulations;
    }

    public void setContractRentalPrice(BigDecimal rentalPrice) {
        contractRentalPrice = rentalPrice;
    }

    public void update(UUID accountId, BigDecimal deposit, BigDecimal rentalPrice, LocalDateTime returnDate, EContractStatus status, LocalDateTime terminationDate) {
        contractAccountId = accountId;
        contractDeposit = deposit;
        contractRentalPrice = rentalPrice;
        contractPremiseReturnDate = returnDate;
        contractStatus = status;
        contractTerminationDate = terminationDate;
    }

    public void setContractRegulations(List<RegulationModel> values) {
        contractRegulations = new LinkedHashSet<>(values);
    }

    public void terminate(LocalDateTime at) {
        contractStatus = EContractStatus.TERMINATED;
        contractTerminationDate = at;
    }

    public void expire() {
        contractStatus = EContractStatus.EXPIRED;
        contractTerminationDate = contractPremiseReturnDate;
    }
}
