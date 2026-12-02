package com.example.premise.repository;

import com.example.premise.model.PremiseBusinessTypeId;
import com.example.premise.model.PremiseBusinessTypeModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PremiseBusinessTypeRepository
        extends JpaRepository<PremiseBusinessTypeModel, PremiseBusinessTypeId> {
    List<PremiseBusinessTypeModel> findAllByIdPremiseId(UUID premiseId);
}
