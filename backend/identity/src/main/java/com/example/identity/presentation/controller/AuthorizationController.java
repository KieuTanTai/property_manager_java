package com.example.identity.presentation.controller;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.application.usecase.AuthorizationUseCase;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.models.role.RoleModel;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.IdListRequest;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.PermissionChangeRequest;
import com.example.identity.presentation.record.authorization.RecordAuthorizationRequests.RoleChangeRequest;
import com.example.identity.security.AuthenticatedGatewayRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/authorization")
public class AuthorizationController {

    private final AuthorizationUseCase authorization;
    private final IMappingHelper mapper;
    private final AuthenticatedGatewayRequest authenticatedGatewayRequest;

    public AuthorizationController(AuthorizationUseCase authorization, IMappingHelper mapper,
            AuthenticatedGatewayRequest authenticatedGatewayRequest) {
        this.authorization = authorization;
        this.mapper = mapper;
        this.authenticatedGatewayRequest = authenticatedGatewayRequest;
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
    public ResponseEntity<?> addAccountRoles(@PathVariable UUID accountId, @RequestBody IdListRequest request,
            HttpServletRequest httpRequest) {
        return assignRoles(accountId, request, true, httpRequest);
    }

    @PutMapping("/accounts/{accountId}/roles")
    public ResponseEntity<?> updateAccountRoles(@PathVariable UUID accountId, @RequestBody IdListRequest request,
            HttpServletRequest httpRequest) {
        return assignRoles(accountId, request, false, httpRequest);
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
    public ResponseEntity<?> addAccountPermissions(@PathVariable UUID accountId, @RequestBody IdListRequest request,
            HttpServletRequest httpRequest) {
        return assignPermissions(accountId, request, true, httpRequest);
    }

    @PutMapping("/accounts/{accountId}/permissions")
    public ResponseEntity<?> updateAccountPermissions(@PathVariable UUID accountId, @RequestBody IdListRequest request,
            HttpServletRequest httpRequest) {
        return assignPermissions(accountId, request, false, httpRequest);
    }

    private ResponseEntity<?> assignRoles(UUID accountId, IdListRequest request, boolean append,
            HttpServletRequest httpRequest) {
        if (!hasPermission(httpRequest, "IDENTITY_ROLE_ASSIGN")) {
            return ResponseEntity.status(403).body(Map.of("error", "Insufficient permission."));
        }
        if (accountId == null || accountId.equals(new UUID(0, 0)) || request == null
                || request.ids() == null || request.ids().isEmpty()
                || request.ids().stream().anyMatch(id -> id == null || id.equals(new UUID(0, 0)))) {
            return bad("Account id and at least one valid role id are required.");
        }
        try {
            return ResponseEntity.ok(authorization.updateAccountRoles(accountId, request.ids(), append));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    private ResponseEntity<?> assignPermissions(UUID accountId, IdListRequest request, boolean append,
            HttpServletRequest httpRequest) {
        if (!hasPermission(httpRequest, "IDENTITY_PERMISSION_ASSIGN")) {
            return ResponseEntity.status(403).body(Map.of("error", "Insufficient permission."));
        }
        if (accountId == null || accountId.equals(new UUID(0, 0)) || request == null
                || request.ids() == null || request.ids().isEmpty()
                || request.ids().stream().anyMatch(id -> id == null || id.equals(new UUID(0, 0)))) {
            return bad("Account id and valid permission ids are required.");
        }

        try {
            return ResponseEntity.ok(authorization.updateAccountPermissions(accountId, request.ids(), append));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    private boolean hasPermission(HttpServletRequest request, String permission) {
        return authenticatedGatewayRequest.resolve(request)
                .map(identity -> identity.permissions().contains(permission))
                .orElse(false);
    }

    private static ResponseEntity<Map<String, String>> bad(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message == null ? "Request is invalid." : message));
    }
}
