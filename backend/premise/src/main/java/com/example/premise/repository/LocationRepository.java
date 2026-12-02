package com.example.premise.repository;

import com.example.premise.model.LocationModel;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<LocationModel, UUID> {
}
