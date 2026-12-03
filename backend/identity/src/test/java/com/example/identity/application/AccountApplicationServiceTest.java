package com.example.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.identity.interfaces.IIdentityHelper;
import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.interfaces.credentials.GoogleIdentity;
import com.example.identity.interfaces.credentials.IGoogleIdentityTokenValidator;
import com.example.identity.interfaces.credentials.IJwtTokenService;
import com.example.identity.interfaces.application.IAccountApplication;
import com.example.identity.interfaces.repository.IAccountRepository;
import com.example.identity.interfaces.repository.IProfileRepository;
import com.example.identity.interfaces.repository.IRoleRepository;
import com.example.identity.models.account.AccountModel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.example.identity.models.profile.UserProfileModel;
import org.junit.jupiter.api.Test;

class AccountApplicationServiceTest {
    private final IAccountRepository accounts = mock(IAccountRepository.class);
    private final IProfileRepository profiles = mock(IProfileRepository.class);
    private final IMappingHelper mapper = mock(IMappingHelper.class);
    private final IGoogleIdentityTokenValidator googleValidator = mock(IGoogleIdentityTokenValidator.class);
    private final IJwtTokenService jwtService = mock(IJwtTokenService.class);
    private final IIdentityHelper identityHelper = mock(IIdentityHelper.class);
    private final AccountApplicationService application = new AccountApplicationService(
            accounts,
            mock(IRoleRepository.class),
            profiles,
            mapper,
            jwtService,
            googleValidator,
            identityHelper);

    @Test
    void getPageUsesOneExtraRowToBuildCursorMetadata() {
        AccountModel first = account();
        AccountModel second = account();
        when(accounts.findPage(null, true, 3)).thenReturn(List.of(first, second, account()));

        var page = application.getPage(null, 2, true);

        assertEquals(List.of(first, second), page.items());
        assertEquals(second.getAccountId(), page.nextCursor());
        assertTrue(page.isHasMore());
        verify(accounts).findPage(null, true, 3);
    }

    @Test
    void googleLoginCreatesAccountForValidatedIdentityWithoutPassword() {
        when(googleValidator.validate("google-id-token"))
                .thenReturn(new GoogleIdentity("google-subject", "person@example.com"));
        when(accounts.findByGoogleId("google-subject")).thenReturn(Optional.empty());
        when(accounts.existsByEmailIgnoreCase("person@example.com")).thenReturn(false);
        when(accounts.save(any(AccountModel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(profiles.findByAccountId(any(UUID.class))).thenReturn(Optional.<UserProfileModel>empty());

        var response = application.loginWithGoogle("google-id-token");

        assertFalse(response.hasPassword());
        verify(accounts).save(org.mockito.ArgumentMatchers.argThat(account ->
                account.getGoogleId().equals("google-subject")
                        && account.getEmail().equals("person@example.com")
                        && account.getPasswordHash() == null));
    }

    @Test
    void updateRangeAcceptsGoogleOnlyAccounts() {
        AccountModel account = account();
        when(identityHelper.isEmailValid("google@example.com")).thenReturn(true);
        when(accounts.findById(account.getAccountId())).thenReturn(Optional.of(account));

        application.updateRange(List.of(new IAccountApplication.AccountUpdate(
                account.getAccountId(), "google@example.com", null, "google-subject", true)));

        assertEquals("google-subject", account.getGoogleId());
        assertNull(account.getPasswordHash());
        verify(accounts).save(account);
    }

    @Test
    void googleOnlyAccountCanSetItsFirstPasswordWithoutAnOldPassword() {
        AccountModel account = new AccountModel("google@example.com", "google-subject", true);
        when(identityHelper.isEmailValid("google@example.com")).thenReturn(true);
        when(identityHelper.isPasswordValid("NewPassword1!")).thenReturn(true);
        when(identityHelper.getHashPassword("NewPassword1!")).thenReturn("password-hash");
        when(accounts.findByEmailIgnoreCase("google@example.com")).thenReturn(Optional.of(account));

        application.changePassword("google@example.com", null, "NewPassword1!");

        assertEquals("password-hash", account.getPasswordHash());
        assertEquals("google-subject", account.getGoogleId());
        verify(accounts).save(account);
    }

    private static AccountModel account() {
        return new AccountModel("user-" + UUID.randomUUID() + "@example.com", "hash");
    }
}
