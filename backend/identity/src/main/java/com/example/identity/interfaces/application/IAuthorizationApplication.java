package com.example.identity.interfaces.application;

import com.example.identity.models.permission.PermissionModel;
import com.example.identity.models.role.RoleModel;
import java.util.List;
import java.util.UUID;

public interface IAuthorizationApplication {

    List<RoleModel> getAllRolesWithPermissions();

    RoleModel getRoleWithPermissions(String roleCode);

    List<PermissionModel> getAllPermissions();

    PermissionModel getPermissionByCode(String permissionCode);

    RoleModel addRole(String name, String description, boolean active, List<UUID> permissionIds);

    RoleModel updateRole(UUID roleId, String name, String description, boolean active, List<UUID> permissionIds);

    int updateAccountRoles(UUID accountId, List<UUID> roleIds, boolean append);

    PermissionModel addPermission(String name, String description, boolean active);

    PermissionModel updatePermission(UUID permissionId, String name, String description, boolean active);

    int updateAccountPermissions(UUID accountId, List<UUID> permissionIds, boolean append);
}
