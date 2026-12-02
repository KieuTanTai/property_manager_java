package com.example.contract.repository;

import com.example.contract.model.ContractViolationModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;
import java.time.LocalDateTime;

public interface ViolationRepository extends JpaRepository<ContractViolationModel, UUID> {

    List<ContractViolationModel> findByContractId(UUID contractId);

    List<ContractViolationModel> findByViolationIdLessThan(UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationContentContainingIgnoreCase(String content, Pageable page);
    List<ContractViolationModel> findByViolationContentContainingIgnoreCaseAndViolationIdLessThan(String content, UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationDateBetween(LocalDateTime from, LocalDateTime to, Pageable page);
    List<ContractViolationModel> findByViolationDateBetweenAndViolationIdLessThan(LocalDateTime from, LocalDateTime to, UUID cursor, Pageable page);
    List<ContractViolationModel> findByViolationIsResolved(boolean resolved, Pageable page);
    List<ContractViolationModel> findByViolationIsResolvedAndViolationIdLessThan(boolean resolved, UUID cursor, Pageable page);
}
