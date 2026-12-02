package com.example.identity.presentation.record.account;

import com.example.identity.presentation.record.profile.RecordProfileResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record RecordAccountResponse(
        UUID accountId,
        String email,
        boolean isActive,
        List<String> roleCodes,
        List<String> rolePermissionCodes,
        List<String> additionalPermissionCodes,
        LocalDateTime accountCreatedAt,
        LocalDateTime accountUpdatedAt,
        RecordProfileResponse userProfile) {
}
