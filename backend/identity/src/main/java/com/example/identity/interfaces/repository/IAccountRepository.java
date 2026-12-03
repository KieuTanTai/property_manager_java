package com.example.identity.interfaces.repository;

import com.example.identity.models.account.AccountModel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IAccountRepository {

    boolean existsByEmailIgnoreCase(String email);

    Optional<AccountModel> findByEmailIgnoreCase(String email);
    Optional<AccountModel> findByGoogleId(String googleId);

    Optional<AccountModel> findById(UUID id);

    List<AccountModel> findAll();

    List<AccountModel> findPage(UUID cursor, Boolean active, int limit);

    List<AccountModel> findByRoleCode(String roleCode);

    AccountModel save(AccountModel account);
}
