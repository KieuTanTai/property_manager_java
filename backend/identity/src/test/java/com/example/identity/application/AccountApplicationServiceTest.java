package com.example.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.interfaces.IIdentityHelper;
import com.example.identity.interfaces.credentials.IJwtTokenService;
import com.example.identity.interfaces.repository.IAccountRepository;
import com.example.identity.interfaces.repository.IProfileRepository;
import com.example.identity.interfaces.repository.IRoleRepository;
import com.example.identity.models.account.AccountModel;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountApplicationServiceTest {
    private final IAccountRepository accounts = mock(IAccountRepository.class);
    private final AccountApplicationService application = new AccountApplicationService(
            accounts,
            mock(IRoleRepository.class),
            mock(IProfileRepository.class),
            mock(IMappingHelper.class),
            mock(IJwtTokenService.class),
            mock(IIdentityHelper.class));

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

    private static AccountModel account() {
        return new AccountModel("user-" + UUID.randomUUID() + "@example.com", "hash");
    }
}
