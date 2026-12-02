package com.example.contract.application;

import java.util.UUID;

public interface PremiseSynchronizer {

    void releasePremises(UUID contractId);
}
