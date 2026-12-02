package com.example.identity.infrastructure.repository;

import com.example.identity.interfaces.repository.IPermissionRepository;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.infrastructure.persistence.repository.PermissionRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PermissionRepositoryAdapter implements IPermissionRepository {

    private final PermissionRepository jpaRepository;

    public PermissionRepositoryAdapter(PermissionRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<PermissionModel> findByCode(String code) {
        return jpaRepository.findByCodeIgnoreCase(code);
    }

    @Override
    public Optional<PermissionModel> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<PermissionModel> findAll() {
        return jpaRepository.findAllByOrderByNameAsc();
    }

    @Override
    public List<PermissionModel> findAllByIds(List<UUID> ids) {
        return jpaRepository.findAllById(ids);
    }

    @Override
    public PermissionModel save(PermissionModel permission) {
        return jpaRepository.save(permission);
    }
}
