package com.example.identity.application.service;

import com.example.identity.application.record.RecordLoginResponse;
import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.application.usecase.AccountUseCase;
import com.example.identity.models.account.AccountModel;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.models.role.RoleModel;
import com.example.identity.repository.AccountRepository;
import com.example.identity.repository.ProfileRepository;
import com.example.identity.repository.RoleRepository;
import com.example.identity.interfaces.IIdentityHelper;
import com.example.identity.interfaces.credentials.IJwtTokenService;
import com.example.identity.interfaces.credentials.GoogleIdentity;
import com.example.identity.interfaces.credentials.IGoogleIdentityTokenValidator;
import com.example.shared.persistence.record.auth.RecordAuthResponse;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService implements AccountUseCase {

    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final ProfileRepository profiles;
    private final IMappingHelper mapper;
    private final IJwtTokenService jwtService;
    private final IGoogleIdentityTokenValidator googleIdentityTokenValidator;
    private final IIdentityHelper identityHelper;

    public AccountService(AccountRepository accounts, RoleRepository roles, ProfileRepository profiles,
            IMappingHelper mapper, IJwtTokenService jwtService, IGoogleIdentityTokenValidator googleIdentityTokenValidator,
            IIdentityHelper identityHelper) {
        this.accounts = accounts;
        this.roles = roles;
        this.profiles = profiles;
        this.mapper = mapper;
        this.jwtService = jwtService;
        this.googleIdentityTokenValidator = googleIdentityTokenValidator;
        this.identityHelper = identityHelper;
    }

    @Override
    @Transactional
    public RecordAuthResponse register(String email, String password) {
        validateCredentials(email, password);
        String normalized = email.trim();
        if (accounts.existsByEmailIgnoreCase(normalized)) {
            throw new IllegalArgumentException("Account email is existed.");
        }
        AccountModel account = new AccountModel(normalized, identityHelper.getHashPassword(password));
        account.addRole(getOrCreateCustomerRole());
        return mapper.mapAuthResponse(accounts.save(account));
    }

    @Override
    @Transactional(readOnly = true)
    public RecordLoginResponse login(String email, String password) {
        validateCredentials(email, password);
        AccountModel account = accounts.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new IllegalArgumentException("Account credentials are invalid."));
        if (!account.isActive() || account.getPasswordHash() == null
                || !identityHelper.verifyPassword(password, account.getPasswordHash())) {
            throw new IllegalArgumentException("Account credentials are invalid.");
        }
        UserProfileModel profile = profiles.findByAccountId(account.getAccountId()).orElse(null);
        return loginResponse(account, profile);
    }

    @Override
    @Transactional
    public RecordLoginResponse loginWithGoogle(String credential) {
        GoogleIdentity google = googleIdentityTokenValidator.validate(credential);
        AccountModel account = accounts.findByGoogleId(google.googleId()).orElse(null);
        if (account == null) {
            account = accounts.findByEmailIgnoreCase(google.email()).orElse(null);
            if (account != null) {
                if (account.getGoogleId() != null && !account.getGoogleId().equals(google.googleId())) {
                    throw new SecurityException("A different Google account is already linked.");
                }
                account.setGoogleId(google.googleId());
                account = accounts.save(account);
            } else {
                account = new AccountModel(google.email(), google.googleId(), true);
                account.addRole(getOrCreateCustomerRole());
                account = accounts.save(account);
            }
        } else if (!account.getEmail().equalsIgnoreCase(google.email())) {
            throw new SecurityException("Google account email does not match the linked account email.");
        }
        if (!account.isActive()) {
            throw new IllegalArgumentException("Account is not active.");
        }
        if (account.getRoles().isEmpty()) {
            account.addRole(getOrCreateCustomerRole());
            account = accounts.save(account);
        }
        UserProfileModel profile = profiles.findByAccountId(account.getAccountId()).orElse(null);
        return loginResponse(account, profile);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountModel> getAllAccounts() {
        return accounts.findAllByOrderByAccountIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public RecordBaseCursorPage<AccountModel> getPage(UUID cursor, int pageSize, Boolean active) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("Page size must be greater than 0.");
        }

        int limit = Math.min(pageSize, 100);
        List<AccountModel> rows = accounts.findCursorPage(cursor, active, PageRequest.of(0, limit + 1));
        boolean hasMore = rows.size() > limit;
        List<AccountModel> items = hasMore ? rows.subList(0, limit) : rows;
        UUID nextCursor = hasMore && !items.isEmpty()
                ? items.get(items.size() - 1).getAccountId()
                : null;
        return new RecordBaseCursorPage<>(items, nextCursor, hasMore);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountModel> getAccountsByRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            throw new IllegalArgumentException("Role code is required.");
        }
        return accounts.findByRoleCode(roleCode.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccountModel> getAccountByEmail(String email) {
        return accounts.findByEmailIgnoreCase(email.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccountModel> getAccountById(UUID id) {
        return accounts.findById(id);
    }

    @Override
    @Transactional
    public int changePassword(String email, String oldPassword, String newPassword) {
        if (!identityHelper.isEmailValid(email) || !identityHelper.isPasswordValid(newPassword)) {
            throw new IllegalArgumentException("A valid email and password are required.");
        }
        AccountModel account = accounts.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new IllegalArgumentException("Account credentials are invalid."));
        String currentPasswordHash = account.getPasswordHash();
        if (!account.isActive()
                || (currentPasswordHash == null && oldPassword != null && !oldPassword.isBlank())
                || (currentPasswordHash != null && (oldPassword == null || oldPassword.isBlank()
                || !identityHelper.verifyPassword(oldPassword, currentPasswordHash)))
                || (oldPassword != null && oldPassword.equals(newPassword))) {
            throw new IllegalArgumentException("Account credentials are invalid.");
        }
        account.setPasswordHash(identityHelper.getHashPassword(newPassword));
        accounts.save(account);
        return 1;
    }

    @Override
    @Transactional
    public int activateAccount(String email) {
        AccountModel account = accounts.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new IllegalArgumentException("Account not found."));
        if (account.isActive()) {
            throw new IllegalArgumentException("Account is already active.");
        
        }account.setActive(true);
        accounts.save(account);
        return 1;
    }

    @Override
    @Transactional
    public int deactivateAccount(String email, String password) {
        AccountModel account = accounts.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new IllegalArgumentException("Account credentials are invalid."));
        if (!account.isActive() || !identityHelper.verifyPassword(password, account.getPasswordHash())) {
            throw new IllegalArgumentException("Account credentials are invalid.");
        }
        account.setActive(false);
        accounts.save(account);
        return 1;
    }

    @Override
    @Transactional
    public int deactivateAccountByAdmin(UUID accountId) {
        AccountModel account = accounts.findById(accountId).orElseThrow(() -> new IllegalArgumentException("Account not found."));
        if (!account.isActive()) {
            throw new IllegalArgumentException("Account is already inactive.");
        
        }account.setActive(false);
        accounts.save(account);
        return 1;
    }

    @Override
    @Transactional
    public int updateRange(List<AccountUpdate> updates) {
        if (updates == null || updates.isEmpty()) {
            throw new IllegalArgumentException("Account updates are required.");
        }
        for (AccountUpdate update : updates) {
            boolean hasPassword = update.passwordHash() != null
                    && !update.passwordHash().isBlank()
                    && update.passwordHash().length() <= 255;
            boolean hasGoogleIdentity = update.googleId() != null
                    && !update.googleId().isBlank()
                    && update.googleId().length() <= 255;
            if (update.accountId() == null
                    || !identityHelper.isEmailValid(update.email())
                    || !hasPassword && !hasGoogleIdentity
                    || update.passwordHash() != null && !hasPassword
                    || update.googleId() != null && !hasGoogleIdentity) {
                throw new IllegalArgumentException("Account updates must contain valid account identifiers, emails, and passwords.");
            }
            AccountModel account = accounts.findById(update.accountId()).orElseThrow(() -> new IllegalArgumentException("Account not found."));
            account.setEmail(update.email());
            account.setPasswordHash(update.passwordHash());
            account.setGoogleId(update.googleId());
            account.setActive(update.active());
            accounts.save(account);
        }
        return updates.size();
    }

    private void validateCredentials(String email, String password) {
        if (!identityHelper.isEmailValid(email) || !identityHelper.isPasswordValid(password)) {
            throw new IllegalArgumentException("A valid email and password are required.");
        }
    }

    private RoleModel getOrCreateCustomerRole() {
        return roles.findByCodeIgnoreCase("customer")
                .orElseGet(() -> roles.save(new RoleModel("customer", "Customer")));
    }

    private RecordLoginResponse loginResponse(AccountModel account, UserProfileModel profile) {
        return new RecordLoginResponse(
                mapper.mapAuthResponse(account),
                profile == null ? null : mapper.mapProfileResponse(profile),
                jwtService.generateAccessToken(account),
                account.getPasswordHash() != null && !account.getPasswordHash().isBlank());
    }
}
