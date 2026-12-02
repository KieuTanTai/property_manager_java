package com.example.identity.interfaces;

import com.example.identity.models.account.AccountModel;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.models.role.RoleModel;
import com.example.identity.models.permission.PermissionModel;
import com.example.identity.presentation.record.profile.RecordProfileResponse;
import com.example.identity.presentation.record.authorization.RecordRoleResponse;
import com.example.identity.presentation.record.authorization.RecordPermissionResponse;
import com.example.shared.persistence.record.auth.RecordAuthResponse;

public interface IMappingHelper {

    RecordAuthResponse mapAuthResponse(AccountModel account);

    RecordProfileResponse mapProfileResponse(UserProfileModel profile);

    RecordRoleResponse mapRoleResponse(RoleModel role);

    RecordPermissionResponse mapPermissionResponse(PermissionModel permission);
}
