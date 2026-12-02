package com.example.identity.interfaces.repository;

import com.example.identity.models.role.RoleModel;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface IRoleRepository {

    Optional<RoleModel> findByCode(String code);

    Optional<RoleModel> findById(UUID id);

    List<RoleModel> findAll();

    RoleModel save(RoleModel role);
}
