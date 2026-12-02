package com.example.identity.interfaces.repository;

import com.example.identity.models.profile.UserProfileModel;
import java.util.Optional;
import java.util.UUID;

public interface IProfileRepository {

    Optional<UserProfileModel> findByAccountId(UUID accountId);

    Optional<UserProfileModel> findById(String identityCode);

    boolean existsById(String identityCode);

    UserProfileModel save(UserProfileModel profile);
}
