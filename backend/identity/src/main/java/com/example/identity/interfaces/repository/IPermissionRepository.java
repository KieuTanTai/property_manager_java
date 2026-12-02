package com.example.identity.interfaces.repository;

import com.example.identity.models.permission.PermissionModel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IPermissionRepository {

    Optional<PermissionModel> findByCode(String code);

    Optional<PermissionModel> findById(UUID id);

    List<PermissionModel> findAll();

    List<PermissionModel> findAllByIds(List<UUID> ids);

    PermissionModel save(PermissionModel permission);
}
