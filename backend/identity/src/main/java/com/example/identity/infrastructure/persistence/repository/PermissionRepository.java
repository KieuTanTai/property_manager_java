package com.example.identity.infrastructure.persistence.repository;

import com.example.identity.models.permission.PermissionModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<PermissionModel,UUID> {
    Optional<PermissionModel> findByCodeIgnoreCase(String code);
    List<PermissionModel> findAllByOrderByNameAsc();
}
