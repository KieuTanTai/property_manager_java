package com.example.premise.repository;

import com.example.premise.model.PremiseModel;
import com.example.shared.enums.EPremiseStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PremiseRepository extends JpaRepository<PremiseModel, UUID> {
    boolean existsByPremiseName(String premiseName);

    boolean existsByPremiseLocationId(UUID locationId);

    Optional<PremiseModel> findFirstByPremiseName(String premiseName);

    List<PremiseModel> findAllByPremiseFloor(int floor);

    List<PremiseModel> findAllByPremiseLocationId(UUID locationId);

    List<PremiseModel> findAllByPremiseIdLessThan(UUID cursor, Pageable pageable);

    List<PremiseModel> findAllByPremiseStatusAndPremiseIdLessThan(
            EPremiseStatus status, UUID cursor, Pageable pageable);

    List<PremiseModel> findAllByPremiseNameContainingAndPremiseIdLessThan(
            String name, UUID cursor, Pageable pageable);

    List<PremiseModel> findAllByPremiseStatus(EPremiseStatus status, Pageable pageable);

    List<PremiseModel> findAllByPremiseNameContaining(String name, Pageable pageable);

    long countByPremiseStatus(EPremiseStatus status);
}
