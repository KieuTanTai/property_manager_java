package com.example.contract.infrastructure;

import com.example.contract.application.PremiseSynchronizer;
import com.example.contract.model.*;
import com.example.contract.repository.ContractRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Component
public class ContractLifecycleScheduler {

    private final ContractRepository contracts;
    private final PremiseSynchronizer sync;
    private final Set<UUID> synced = Collections.synchronizedSet(new HashSet<>());

    public ContractLifecycleScheduler(ContractRepository contracts, PremiseSynchronizer sync) {
        this.contracts = contracts;
        this.sync = sync;
    }

    @Scheduled(fixedDelayString = "${contract.lifecycle.interval-ms:15000}")
    @Transactional
    public void process() {
        contracts.findByContractStatusAndContractPremiseReturnDateLessThanEqual(
                EContractStatus.SIGNED, LocalDateTime.now(ZoneOffset.UTC)).forEach(ContractModel::expire);
        contracts.flush();
        for (ContractModel c : contracts.findByContractStatusIn(List.of(EContractStatus.EXPIRED, EContractStatus.TERMINATED))) {
            if (!synced.contains(c.getContractId()))try {
                sync.releasePremises(c.getContractId());
                synced.add(c.getContractId());
            } catch (RuntimeException ignored) {/* retried next scheduled pass */
            }
        }
    }
}
