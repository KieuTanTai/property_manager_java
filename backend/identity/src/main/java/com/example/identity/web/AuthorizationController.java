package com.example.identity.web;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.interfaces.application.IAuthorizationApplication;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.models.role.RoleModel;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.IdListRequest;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.PermissionChangeRequest;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.RoleChangeRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/authorization")
public class AuthorizationController {

    private final IAuthorizationApplication authorization;
    private final IMappingHelper mapper;

    public AuthorizationController(IAuthorizationApplication authorization, IMappingHelper mapper) {
        this.authorization = authorization;
        this.mapper = mapper;
    }

    @GetMapping("/roles")
    public ResponseEntity<?> getRoles() {
        List<RoleModel> roles = authorization.getAllRolesWithPermissions();
        if (roles.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "No roles found."));
        }
        return ResponseEntity.ok(roles.stream().map(mapper::mapRoleResponse).toList());
    }

    @GetMapping("/roles/{roleCode}")
    public ResponseEntity<?> getRole(@PathVariable String roleCode) {
        try {
            return ResponseEntity.ok(mapper.mapRoleResponse(authorization.getRoleWithPermissions(roleCode.toLowerCase(Locale.ROOT))));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @GetMapping("/permissions")
    public ResponseEntity<?> getPermissions() {
        List<PermissionModel> permissions = authorization.getAllPermissions();
        if (permissions.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "No permissions found."));
        }
        return ResponseEntity.ok(permissions.stream().map(mapper::mapPermissionResponse).toList());
    }

    @GetMapping("/permissions/{permissionCode}")
    public ResponseEntity<?> getPermission(@PathVariable String permissionCode) {
        try {
            return ResponseEntity.ok(mapper.mapPermissionResponse(authorization.getPermissionByCode(PermissionModel.codeFromName(permissionCode))));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PostMapping("/roles")
    public ResponseEntity<?> addRole(@RequestBody RoleChangeRequest request) {
        try {
            authorization.addRole(request.name(), request.description(), request.isActive(), request.permissionIds());
            return ResponseEntity.ok(1);
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PutMapping("/roles/{roleId}")
    public ResponseEntity<?> updateRole(@PathVariable UUID roleId, @RequestBody RoleChangeRequest request) {
        try {
            authorization.updateRole(roleId, request.name(), request.description(), request.isActive(), request.permissionIds());
            return ResponseEntity.ok(1);
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PostMapping("/accounts/{accountId}/roles")
    public ResponseEntity<?> addAccountRoles(@PathVariable UUID accountId, @RequestBody IdListRequest request) {
        return assignRoles(accountId, request, true);
    }

    @PutMapping("/accounts/{accountId}/roles")
    public ResponseEntity<?> updateAccountRoles(@PathVariable UUID accountId, @RequestBody IdListRequest request) {
        return assignRoles(accountId, request, false);
    }

    @PostMapping("/permissions")
    public ResponseEntity<?> addPermission(@RequestBody PermissionChangeRequest request) {
        try {
            authorization.addPermission(request.name(), request.description(), request.isActive());
            return ResponseEntity.ok(1);
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PutMapping("/permissions/{permissionId}")
    public ResponseEntity<?> updatePermission(@PathVariable UUID permissionId, @RequestBody PermissionChangeRequest request) {
        try {
            authorization.updatePermission(permissionId, request.name(), request.description(), request.isActive());
            return ResponseEntity.ok(1);
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PostMapping("/accounts/{accountId}/permissions")
    public ResponseEntity<?> addAccountPermissions(@PathVariable UUID accountId, @RequestBody IdListRequest request) {
        return assignPermissions(accountId, request, true);
    }

    @PutMapping("/accounts/{accountId}/permissions")
    public ResponseEntity<?> updateAccountPermissions(@PathVariable UUID accountId, @RequestBody IdListRequest request) {
        return assignPermissions(accountId, request, false);
    }

    private ResponseEntity<?> assignRoles(UUID accountId, IdListRequest request, boolean append) {
        if (accountId == null || accountId.equals(new UUID(0, 0)) || request == null) {
            return bad("Account id and at least one valid role id are required.");
        }
        try {
            return ResponseEntity.ok(authorization.updateAccountRoles(accountId, request.ids(), append));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    private ResponseEntity<?> assignPermissions(UUID accountId, IdListRequest request, boolean append) {
        if (accountId == null || accountId.equals(new UUID(0, 0)) || request == null) {
            return bad("Account id and valid permission ids are required.");
        }
        try {
            return ResponseEntity.ok(authorization.updateAccountPermissions(accountId, request.ids(), append));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    private static ResponseEntity<Map<String, String>> bad(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message == null ? "Request is invalid." : message));
    }
}
