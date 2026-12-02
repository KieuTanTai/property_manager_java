package com.example.identity.infrastructure.repository;

import com.example.shared.interfaces.UnitOfWork;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

@Component
public class IdentityUnitOfWork implements UnitOfWork {

    private final EntityManager entityManager;

    public IdentityUnitOfWork(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public int saveChanges() {
        entityManager.flush();
        return 1;
    }
}
