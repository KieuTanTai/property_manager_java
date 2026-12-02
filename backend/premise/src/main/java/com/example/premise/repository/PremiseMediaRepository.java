package com.example.premise.repository;

import com.example.premise.model.PremiseMediaModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PremiseMediaRepository extends JpaRepository<PremiseMediaModel, Integer> {
    List<PremiseMediaModel> findAllByPremiseMediaPremiseIdOrderByPremiseMediaId(UUID premiseId);
}
