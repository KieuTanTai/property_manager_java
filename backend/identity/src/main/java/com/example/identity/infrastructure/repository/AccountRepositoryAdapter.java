package com.example.identity.infrastructure.repository;

import com.example.identity.interfaces.repository.IAccountRepository;
import com.example.identity.models.account.AccountModel;
import com.example.identity.infrastructure.persistence.repository.AccountRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountRepositoryAdapter implements IAccountRepository {

    private final AccountRepository jpaRepository;

    public AccountRepositoryAdapter(AccountRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByEmailIgnoreCase(String email) {
        return jpaRepository.existsByEmailIgnoreCase(email);
    }

    @Override
    public Optional<AccountModel> findByEmailIgnoreCase(String email) {
        return jpaRepository.findByEmailIgnoreCase(email);
    }

    @Override
    public Optional<AccountModel> findByGoogleId(String googleId) {
        return jpaRepository.findByGoogleId(googleId);
    }

    @Override
    public Optional<AccountModel> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<AccountModel> findAll() {
        return jpaRepository.findAll(Sort.by("accountId"));
    }

    @Override
    public List<AccountModel> findPage(UUID cursor, Boolean active, int limit) {
        return jpaRepository.findCursorPage(
                cursor, active, PageRequest.of(0, limit));
    }

    @Override
    public List<AccountModel> findByRoleCode(String roleCode) {
        return jpaRepository.findByRoleCode(roleCode);
    }

    @Override
    public AccountModel save(AccountModel account) {
        return jpaRepository.save(account);
    }
}
