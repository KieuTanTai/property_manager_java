package com.example.contract.repository;

import com.example.contract.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;

public interface ContractRepository extends JpaRepository<ContractModel, UUID> {

    List<ContractModel> findByContractIdLessThan(UUID cursor, Pageable page);

    List<ContractModel> findByContractStatus(EContractStatus status, Pageable page);

    List<ContractModel> findByContractStatusAndContractIdLessThan(EContractStatus status, UUID cursor, Pageable page);

    List<ContractModel> findByContractStatusOrderByContractId(EContractStatus status);

    List<ContractModel> findByContractIdGreaterThanOrderByContractId(UUID cursor);

    List<ContractModel> findByContractStatusAndContractPremiseReturnDateLessThanEqual(EContractStatus status, java.time.LocalDateTime due);

    List<ContractModel> findByContractStatusIn(Collection<EContractStatus> statuses);
}
