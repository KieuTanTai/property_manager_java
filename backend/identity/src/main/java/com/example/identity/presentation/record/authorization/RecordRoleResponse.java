package com.example.identity.presentation.record.authorization;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RecordRoleResponse(UUID roleId, String roleCode, String roleName, String roleDescription,
        boolean roleIsActive, Instant roleCreatedAt, Instant roleUpdatedAt, List<RecordPermissionResponse> permissions) {}
