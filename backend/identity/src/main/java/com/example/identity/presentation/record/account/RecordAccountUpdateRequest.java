package com.example.identity.presentation.record.account;

import java.util.UUID;

public record RecordAccountUpdateRequest(
        UUID accountId,
        String accountEmail,
        String accountPassword,
        String accountGoogleId,
        boolean accountIsActive) {}
