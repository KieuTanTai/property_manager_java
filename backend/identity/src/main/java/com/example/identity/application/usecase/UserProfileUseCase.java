package com.example.identity.application.usecase;

import com.example.identity.models.profile.UserProfileModel;
import java.util.UUID;
import java.util.Optional;

public interface UserProfileUseCase {

    UserProfileModel getByAccountId(UUID accountId);

    Optional<UserProfileModel> getByAccountIdOptional(UUID accountId);

    UserProfileModel getByIdentityCode(String identityCode);

    UserProfileModel create(String identityCode, UUID accountId);

    UserProfileModel update(String identityCode, UUID accountId, UserProfileModel.ProfileUpdate update);
}
