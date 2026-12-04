package com.example.premise.application.service;

import com.example.premise.application.usecase.PremiseStatisticUseCase;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.shared.enums.EPremiseStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PremiseStatisticService implements PremiseStatisticUseCase {
    private final PremiseRepository premises;
    private final LocationRepository locations;

    public PremiseStatisticService(PremiseRepository premises, LocationRepository locations) {
        this.premises = premises;
        this.locations = locations;
    }

    @Override
    @Transactional(readOnly = true)
    public long getPremiseCount() {
        return premises.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long getRentedPremiseCount() {
        return premises.countByPremiseStatus(EPremiseStatus.RENTED);
    }

    @Override
    @Transactional(readOnly = true)
    public long getLocationCount() {
        return locations.count();
    }
}
