package com.example.identity.interfaces.application;

import com.example.identity.application.record.RecordLoginResponse;
import com.example.identity.models.account.AccountModel;
import com.example.shared.persistence.record.auth.RecordAuthResponse;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IAccountApplication {

    RecordAuthResponse register(String email, String password);

    RecordLoginResponse login(String email, String password);

    RecordLoginResponse loginWithGoogle(String credential);

    List<AccountModel> getAllAccounts();

    RecordBaseCursorPage<AccountModel> getPage(UUID cursor, int pageSize, Boolean active);

    List<AccountModel> getAccountsByRoleCode(String roleCode);

    Optional<AccountModel> getAccountByEmail(String email);

    Optional<AccountModel> getAccountById(UUID id);

    int changePassword(String email, String oldPassword, String newPassword);

    int activateAccount(String email);

    int deactivateAccount(String email, String password);

    int deactivateAccountByAdmin(UUID accountId);

    int updateRange(List<AccountUpdate> accounts);

    record AccountUpdate(UUID accountId, String email, String passwordHash, String googleId, boolean active) {}
}
