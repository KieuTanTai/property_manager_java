package com.example.contract.repository;

import com.example.contract.model.ContractViolationModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
import java.time.LocalDateTime;

public interface ViolationRepository extends JpaRepository<ContractViolationModel, UUID> {

    List<ContractViolationModel> findByContractId(UUID contractId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select violation from ContractViolationModel violation "
            + "where violation.contractId = :contractId "
            + "and violation.violationIsResolved = false "
            + "and violation.violationIsDeleted = false "
            + "and not exists (select link.invoiceViolationId from InvoiceViolationModel link "
            + "where link.violationId = violation.violationId) "
            + "order by violation.violationDate asc")
    List<ContractViolationModel> findUnbilledForContractForUpdate(@Param("contractId") UUID contractId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select violation from ContractViolationModel violation where violation.violationId = :id")
    Optional<ContractViolationModel> findByIdForUpdate(@Param("id") UUID id);

    List<ContractViolationModel> findByViolationIdLessThan(UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationContentContainingIgnoreCase(String content, Pageable page);
    List<ContractViolationModel> findByViolationContentContainingIgnoreCaseAndViolationIdLessThan(String content, UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationDateBetween(LocalDateTime from, LocalDateTime to, Pageable page);
    List<ContractViolationModel> findByViolationDateBetweenAndViolationIdLessThan(LocalDateTime from, LocalDateTime to, UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationIsResolved(boolean resolved, Pageable page);
    List<ContractViolationModel> findByViolationIsResolvedAndViolationIdLessThan(boolean resolved, UUID cursor, Pageable page);
}
