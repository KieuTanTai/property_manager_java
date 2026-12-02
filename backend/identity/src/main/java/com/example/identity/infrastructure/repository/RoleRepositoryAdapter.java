package com.example.identity.infrastructure.repository;

import com.example.identity.interfaces.repository.IRoleRepository;
import com.example.identity.models.role.RoleModel;
import com.example.identity.infrastructure.persistence.repository.RoleRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

@Repository
public class RoleRepositoryAdapter implements IRoleRepository {

    private final RoleRepository jpaRepository;

    public RoleRepositoryAdapter(RoleRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<RoleModel> findByCode(String code) {
        return jpaRepository.findByCodeIgnoreCase(code);
    }

    @Override
    public Optional<RoleModel> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<RoleModel> findAll() {
        return jpaRepository.findAllByOrderByNameAsc();
    }

    @Override
    public RoleModel save(RoleModel role) {
        return jpaRepository.save(role);
    }
}
