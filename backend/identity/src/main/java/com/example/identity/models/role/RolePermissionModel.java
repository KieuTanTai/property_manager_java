package com.example.identity.models.role;

import com.example.identity.models.permission.PermissionModel;
import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "role_permission")
@IdClass(RolePermissionModel.Key.class)
public class RolePermissionModel {

    @Id
    @Column(name = "role_id", length = 36)
    private UUID roleId;
    @Id
    @Column(name = "permission_id", length = 36)
    private UUID permissionId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", insertable = false, updatable = false)
    private RoleModel role;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "permission_id", insertable = false, updatable = false)
    private PermissionModel permission;
    @Column(name = "assigned_at", insertable = false, updatable = false)
    private Instant assignedAt;

    protected RolePermissionModel() {
    }

    public RolePermissionModel(RoleModel role, PermissionModel permission) {
        this.role = role;
        this.permission = permission;
        this.roleId = role.getId();
        this.permissionId = permission.getId();
    }

    public UUID getRoleId() {
        return roleId;
    }

    public UUID getPermissionId() {
        return permissionId;
    }

    public PermissionModel getPermission() {
        return permission;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public static class Key implements Serializable {

        public UUID roleId;
        public UUID permissionId;

        public Key() {
        }

        public Key(UUID roleId, UUID permissionId) {
            this.roleId = roleId;
            this.permissionId = permissionId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(roleId, key.roleId) && Objects.equals(permissionId, key.permissionId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(roleId, permissionId);
        }
    }
}
