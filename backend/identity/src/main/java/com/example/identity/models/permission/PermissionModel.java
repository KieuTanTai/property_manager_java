package com.example.identity.models.permission;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "permission")
public class PermissionModel {

    @Id
    @Column(name = "permission_id", length = 36)
    private UUID id;
    @Column(name = "permission_code", nullable = false, unique = true, length = 50)
    private String code;
    @Column(name = "permission_name", nullable = false, unique = true, length = 150)
    private String name;
    @Column(name = "permission_description", length = 300)
    private String description;
    @Column(name = "permission_is_active", nullable = false)
    private boolean active = true;
    @Column(name = "permission_created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "permission_updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected PermissionModel() {
    }

    public PermissionModel(String code, String name, String description, boolean active) {
        this.id = UUID.randomUUID();
        this.code = code;
        this.name = name;
        this.description = description;
        this.active = active;
    }

    public String getCode() {
        return code;
    }

    public UUID getId() {
        return id;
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

    public static String codeFromName(String name) {
        return name.trim().replaceAll("([a-z0-9])([A-Z])", "$1_$2").replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_|_$", "").toUpperCase(java.util.Locale.ROOT);
    }
}
