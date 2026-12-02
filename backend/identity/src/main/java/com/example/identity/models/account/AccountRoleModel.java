package com.example.identity.models.account;

import com.example.identity.models.role.RoleModel;
import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "account_role")
@IdClass(AccountRoleModel.Key.class)
public class AccountRoleModel {

    @Id
    @Column(name = "account_id", length = 36)
    private UUID accountId;
    @Id
    @Column(name = "role_id", length = 36)
    private UUID roleId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private AccountModel account;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id", insertable = false, updatable = false)
    private RoleModel role;
    @Column(name = "assigned_at", insertable = false, updatable = false)
    private Instant assignedAt;

    protected AccountRoleModel() {
    }

    public AccountRoleModel(AccountModel account, RoleModel role) {
        this.account = account;
        this.role = role;
        this.accountId = account.getAccountId();
        this.roleId = role.getId();
    }

    public UUID getAccountId() {
        return accountId;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public RoleModel getRole() {
        return role;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public static class Key implements Serializable {

        public UUID accountId;
        public UUID roleId;

        public Key() {
        }

        public Key(UUID accountId, UUID roleId) {
            this.accountId = accountId;
            this.roleId = roleId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(accountId, key.accountId) && Objects.equals(roleId, key.roleId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(accountId, roleId);
        }
    }
}
