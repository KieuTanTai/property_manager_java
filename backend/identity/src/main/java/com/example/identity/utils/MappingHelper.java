package com.example.identity.utils;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.models.account.AccountModel;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.models.role.RoleModel;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.presentation.record.authorization.RecordRoleResponse;
import com.example.identity.presentation.record.authorization.RecordPermissionResponse;
import com.example.identity.presentation.record.profile.RecordProfileResponse;
import com.example.shared.persistence.record.auth.RecordAuthResponse;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class MappingHelper implements IMappingHelper {

    @Override
    public RecordAuthResponse mapAuthResponse(AccountModel account) {
        List<String> roleCodes = account.getRoles().stream().map(role -> role.getCode()).distinct().toList();
        List<String> rolePermissions = account.getRoles().stream().flatMap(role -> role.getPermissions().stream()).map(permission -> permission.getCode()).distinct().toList();
        List<String> additional = account.getAdditionalPermissions().stream().map(permission -> permission.getCode()).distinct().toList();
        return new RecordAuthResponse(account.getAccountId(), account.getEmail(), account.isActive(), roleCodes, rolePermissions, additional,
                LocalDateTime.ofInstant(account.getCreatedAt(), ZoneOffset.UTC), LocalDateTime.ofInstant(account.getUpdatedAt(), ZoneOffset.UTC));
    }

    @Override
    public RecordProfileResponse mapProfileResponse(UserProfileModel profile) {
        return new RecordProfileResponse(profile.getIdentityCode(), profile.getAccountId(), profile.getFirstName(), profile.getLastName(),
                profile.getPhoneNumber(), profile.getAddress(), profile.getAvatarUrl(), profile.getDateOfBirth(), profile.getGender());
    }

    @Override
    public RecordRoleResponse mapRoleResponse(RoleModel role) {
        return new RecordRoleResponse(role.getId(), role.getCode(), role.getName(), role.getDescription(), role.isActive(), role.getCreatedAt(), role.getUpdatedAt(), role.getPermissions().stream().map(this::mapPermissionResponse).toList());
    }

    @Override
    public RecordPermissionResponse mapPermissionResponse(PermissionModel permission) {
        return new RecordPermissionResponse(permission.getId(), permission.getCode(), permission.getName(), permission.getDescription(), permission.isActive(), permission.getCreatedAt(), permission.getUpdatedAt());
    }
}
