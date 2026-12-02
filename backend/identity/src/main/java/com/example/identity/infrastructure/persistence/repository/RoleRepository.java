package com.example.identity.infrastructure.persistence.repository;

import com.example.identity.models.role.RoleModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface RoleRepository extends JpaRepository<RoleModel, UUID> {
    Optional<RoleModel> findByCodeIgnoreCase(String code);
    List<RoleModel> findAllByOrderByNameAsc();
}
