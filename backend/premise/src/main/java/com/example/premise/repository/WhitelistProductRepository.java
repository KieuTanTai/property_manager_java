package com.example.premise.repository;

import com.example.premise.model.WhitelistProductModel;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WhitelistProductRepository extends JpaRepository<WhitelistProductModel, UUID> {
    boolean existsByWhitelistProductName(String name);

    boolean existsByWhitelistProductNameAndWhitelistProductIdNot(String name, UUID id);
}
