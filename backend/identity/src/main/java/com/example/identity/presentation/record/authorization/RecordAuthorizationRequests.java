package com.example.identity.presentation.record.authorization;

import java.util.List;
import java.util.UUID;

public final class RecordAuthorizationRequests {

    private RecordAuthorizationRequests() {
    }

    public record IdListRequest(List<UUID> ids) {}

    public record RoleChangeRequest(String name, String description, boolean isActive, List<UUID> permissionIds) {}

    public record PermissionChangeRequest(String name, String description, boolean isActive) {}
}
