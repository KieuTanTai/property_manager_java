package com.example.identity.presentation.record.authorization;

import java.time.Instant;
import java.util.UUID;

public record RecordPermissionResponse(UUID permissionId, String permissionCode, String permissionName,
        String permissionDescription, boolean permissionIsActive, Instant permissionCreatedAt, Instant permissionUpdatedAt) {}
