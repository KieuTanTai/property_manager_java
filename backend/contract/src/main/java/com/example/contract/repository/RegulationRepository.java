package com.example.contract.repository;

import com.example.contract.model.RegulationModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;

public interface RegulationRepository extends JpaRepository<RegulationModel, UUID> {

    List<RegulationModel> findByRegulationIsActive(boolean active);
    List<RegulationModel> findByRegulationIsActive(boolean active, Pageable page);
    List<RegulationModel> findByRegulationIdLessThan(UUID cursor, Pageable page);
    List<RegulationModel> findByRegulationIsActiveAndRegulationIdLessThan(boolean active, UUID cursor, Pageable page);

    Optional<RegulationModel> findByRegulationNameIgnoreCase(String name);
}
