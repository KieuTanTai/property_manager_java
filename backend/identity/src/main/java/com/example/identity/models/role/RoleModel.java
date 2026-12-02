package com.example.identity.models.role;

import jakarta.persistence.*;
import com.example.identity.models.permission.PermissionModel;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "role")
public class RoleModel {

    @Id
    @Column(name = "role_id", length = 36)
    private UUID id;
    @Column(name = "role_code", nullable = false, unique = true, length = 50)
    private String code;
    @Column(name = "role_name", nullable = false, unique = true, length = 150)
    private String name;
    @Column(name = "role_description", length = 300)
    private String description;
    @Column(name = "role_is_active", nullable = false)
    private boolean active = true;
    @Column(name = "role_created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "role_updated_at", insertable = false, updatable = false)
    private Instant updatedAt;
    @OneToMany(mappedBy = "role", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<RolePermissionModel> permissionLinks = new LinkedHashSet<>();

    protected RoleModel() {
    }

    public RoleModel(String code, String name) {
        this(code, name, null, true);
    }

    public RoleModel(String code, String name, String description, boolean active) {
        this.id = UUID.randomUUID();
        this.code = code;
        this.name = name;
        this.description = description;
        this.active = active;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(String name, String description, boolean active) {
        this.name = name;
        this.description = description;
        this.active = active;
    }

    public void setPermissions(Collection<PermissionModel> permissions) {
        permissionLinks.clear();
        if (permissions != null) {
            permissions.forEach(permission -> permissionLinks.add(new RolePermissionModel(this, permission)));
    
        }}

    public static String codeFromName(String name) {
        return name.trim().replaceAll("([a-z0-9])([A-Z])", "$1_$2").replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_|_$", "").toLowerCase(Locale.ROOT);
    }

    public Set<PermissionModel> getPermissions() {
        Set<PermissionModel> result = new LinkedHashSet<>();
        permissionLinks.forEach(link -> result.add(link.getPermission()));
        return result;
    }
}
