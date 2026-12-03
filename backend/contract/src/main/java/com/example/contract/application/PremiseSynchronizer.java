package com.example.contract.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface PremiseSynchronizer {

    BigDecimal assignPremises(UUID contractId, List<UUID> premiseIds);

    void setPremisesStatus(UUID contractId, String status);

    void releasePremises(UUID contractId);
}
