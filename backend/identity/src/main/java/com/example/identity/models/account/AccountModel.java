package com.example.identity.models.account;

import jakarta.persistence.*;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.models.role.RoleModel;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "account")
public class AccountModel {

    @Id
    @Column(name = "account_id", length = 36)
    private UUID accountId;
    @Column(name = "account_email", nullable = false, unique = true, length = 255)
    private String email;
    @Column(name = "account_password", length = 255)
    private String passwordHash;
    @Column(name = "account_google_id", unique = true, length = 255)
    private String googleId;
    @Column(name = "account_is_active", nullable = false)
    private boolean active = true;
    @Column(name = "account_created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "account_updated_at", insertable = false, updatable = false)
    private Instant updatedAt;
    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<AccountRoleModel> roleLinks = new LinkedHashSet<>();
    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<AccountAdditionalPermissionModel> permissionLinks = new LinkedHashSet<>();

    protected AccountModel() {
    }

    public AccountModel(String email, String passwordHash) {
        this.accountId = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public AccountModel(String email, String googleId, boolean active) {
        if (email == null || email.isBlank() || email.length() > 255
                || googleId == null || googleId.isBlank() || googleId.length() > 255) {
            throw new IllegalArgumentException("Account email and Google identity are required.");
        }
        this.accountId = UUID.randomUUID();
        this.email = email;
        this.googleId = googleId;
        this.active = active;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getGoogleId() {
        return googleId;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt == null ? Instant.now() : createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt == null ? getCreatedAt() : updatedAt;
    }

    public Set<RoleModel> getRoles() {
        Set<RoleModel> result = new LinkedHashSet<>();
        roleLinks.forEach(link -> result.add(link.getRole()));
        return result;
    }

    public Set<PermissionModel> getAdditionalPermissions() {
        Set<PermissionModel> result = new LinkedHashSet<>();
        permissionLinks.forEach(link -> result.add(link.getPermission()));
        return result;
    }

    public void setRoles(Collection<RoleModel> roles) {
        roleLinks.clear();
        if (roles != null) {
            roles.forEach(role -> roleLinks.add(new AccountRoleModel(this, role)));
        }
    }

    public void addRole(RoleModel role) {
        if (role != null && roleLinks.stream().noneMatch(link -> link.getRoleId().equals(role.getId()))) {
            roleLinks.add(new AccountRoleModel(this, role));
        }
    }

    public void setAdditionalPermissions(Collection<PermissionModel> permissions) {
        permissionLinks.clear();
        if (permissions != null) {
            permissions.forEach(permission -> permissionLinks.add(new AccountAdditionalPermissionModel(this, permission)));
        }
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setGoogleId(String googleId) {
        if (googleId != null && (googleId.isBlank() || googleId.length() > 255)) {
            throw new IllegalArgumentException("Google identity must not exceed 255 characters.");
        }
        this.googleId = googleId;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
