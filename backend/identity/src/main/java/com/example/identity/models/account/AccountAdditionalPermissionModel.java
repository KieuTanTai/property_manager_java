package com.example.identity.models.account;

import com.example.identity.models.permission.PermissionModel;
import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "account_additional_permission")
@IdClass(AccountAdditionalPermissionModel.Key.class)
public class AccountAdditionalPermissionModel {

    @Id
    @Column(name = "account_id", length = 36)
    private UUID accountId;
    @Id
    @Column(name = "permission_id", length = 36)
    private UUID permissionId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private AccountModel account;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "permission_id", insertable = false, updatable = false)
    private PermissionModel permission;
    @Column(name = "assigned_at", insertable = false, updatable = false)
    private Instant assignedAt;

    protected AccountAdditionalPermissionModel() {
    }

    public AccountAdditionalPermissionModel(AccountModel account, PermissionModel permission) {
        this.account = account;
        this.permission = permission;
        this.accountId = account.getAccountId();
        this.permissionId = permission.getId();
    }

    public UUID getAccountId() {
        return accountId;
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

        public UUID accountId;
        public UUID permissionId;

        public Key() {
        }

        public Key(UUID accountId, UUID permissionId) {
            this.accountId = accountId;
            this.permissionId = permissionId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(accountId, key.accountId) && Objects.equals(permissionId, key.permissionId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(accountId, permissionId);
        }
    }
}
