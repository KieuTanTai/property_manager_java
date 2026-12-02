package com.example.identity.application;

import com.example.identity.interfaces.application.IAuthorizationApplication;
import com.example.identity.interfaces.repository.IAccountRepository;
import com.example.identity.interfaces.repository.IPermissionRepository;
import com.example.identity.interfaces.repository.IRoleRepository;
import com.example.identity.models.account.AccountModel;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.models.role.RoleModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AuthorizationApplicationService implements IAuthorizationApplication {

    private final IAccountRepository accounts;
    private final IRoleRepository roles;
    private final IPermissionRepository permissions;

    public AuthorizationApplicationService(IAccountRepository accounts, IRoleRepository roles, IPermissionRepository permissions) {
        this.accounts = accounts;
        this.roles = roles;
        this.permissions = permissions;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleModel> getAllRolesWithPermissions() {
        return roles.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public RoleModel getRoleWithPermissions(String code) {
        return roles.findByCode(code).orElseThrow(() -> new IllegalArgumentException("Role not found."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermissionModel> getAllPermissions() {
        return permissions.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public PermissionModel getPermissionByCode(String code) {
        return permissions.findByCode(code).orElseThrow(() -> new IllegalArgumentException("Permission not found."));
    }

    @Override
    @Transactional
    public RoleModel addRole(String name, String description, boolean active, List<UUID> permissionIds) {
        validateName(name, 150);
        validateDescription(description);
        List<PermissionModel> linked = resolvePermissions(permissionIds);
        RoleModel role = new RoleModel(RoleModel.codeFromName(name), name, description, active);
        role.setPermissions(linked);
        return roles.save(role);
    }

    @Override
    @Transactional
    public RoleModel updateRole(UUID id, String name, String description, boolean active, List<UUID> permissionIds) {
        validateName(name, 150);
        validateDescription(description);
        RoleModel role = roles.findById(id).orElseThrow(() -> new IllegalArgumentException("Role not found."));
        role.update(name, description, active);
        role.setPermissions(resolvePermissions(permissionIds));
        return roles.save(role);
    }

    @Override
    @Transactional
    public int updateAccountRoles(UUID id, List<UUID> ids, boolean append) {
        AccountModel account = accounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Account not found."));
        List<RoleModel> selected = resolveRoles(ids);
        if (append) {
            Set<UUID> current = account.getRoles().stream().map(RoleModel::getId).collect(java.util.stream.Collectors.toSet());
            List<RoleModel> merged = new ArrayList<>(account.getRoles());
            selected.stream().filter(role -> current.add(role.getId())).forEach(merged::add);
            account.setRoles(merged);
        } else {
            account.setRoles(selected);
        
        }accounts.save(account);
        return selected.size();
    }

    @Override
    @Transactional
    public PermissionModel addPermission(String name, String description, boolean active) {
        validateName(name, 150);
        validateDescription(description);
        return permissions.save(new PermissionModel(PermissionModel.codeFromName(name), name, description, active));
    }

    @Override
    @Transactional
    public PermissionModel updatePermission(UUID id, String name, String description, boolean active) {
        validateName(name, 150);
        validateDescription(description);
        PermissionModel permission = permissions.findById(id).orElseThrow(() -> new IllegalArgumentException("Permission not found."));
        permission.update(name, description, active);
        return permissions.save(permission);
    }

    @Override
    @Transactional
    public int updateAccountPermissions(UUID id, List<UUID> ids, boolean append) {
        AccountModel account = accounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Account not found."));
        List<PermissionModel> selected = resolvePermissions(ids);
        if (append) {
            Set<UUID> current = account.getAdditionalPermissions().stream().map(PermissionModel::getId).collect(java.util.stream.Collectors.toSet());
            List<PermissionModel> merged = new ArrayList<>(account.getAdditionalPermissions());
            selected.stream().filter(permission -> current.add(permission.getId())).forEach(merged::add);
            account.setAdditionalPermissions(merged);
        } else {
            account.setAdditionalPermissions(selected);
        
        }accounts.save(account);
        return selected.size();
    }

    private List<PermissionModel> resolvePermissions(List<UUID> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("At least one valid permission id is required.");
        }
        List<PermissionModel> resolved = permissions.findAllByIds(ids.stream().distinct().toList());
        if (resolved.size() != ids.stream().distinct().count()) {
            throw new IllegalArgumentException("One or more permissions were not found.");
        
        }return resolved;
    }

    private List<RoleModel> resolveRoles(List<UUID> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("At least one valid role id is required.");
        }
        List<RoleModel> resolved = ids.stream().distinct().map(id -> roles.findById(id).orElseThrow(() -> new IllegalArgumentException("One or more roles were not found."))).toList();
        return resolved;
    }

    private static void validateName(String name, int max) {
        if (name == null || name.isBlank() || name.length() > max) {
            throw new IllegalArgumentException("Name is required and must not exceed " + max + " characters.");
    
        }}

    private static void validateDescription(String description) {
        if (description != null && description.length() > 300) {
            throw new IllegalArgumentException("Description must not exceed 300 characters.");
    
        }}
}
