package com.example.identity.application;

import com.example.identity.interfaces.application.IUserProfileApplication;
import com.example.identity.interfaces.repository.IProfileRepository;
import com.example.identity.models.profile.UserProfileModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import java.util.UUID;

@Service
public class UserProfileApplicationService implements IUserProfileApplication {

    private final IProfileRepository profiles;

    public UserProfileApplicationService(IProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "identityProfileByAccount", key = "#accountId")
    public UserProfileModel getByAccountId(UUID accountId) {
        return profiles.findByAccountId(accountId).orElseThrow(() -> new IllegalArgumentException("Profile was not found."));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Optional<UserProfileModel> getByAccountIdOptional(UUID accountId) {
        return profiles.findByAccountId(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "identityProfileByCode", key = "#code")
    public UserProfileModel getByIdentityCode(String code) {
        return profiles.findById(code).orElseThrow(() -> new IllegalArgumentException("Profile was not found."));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {"identityProfileByAccount", "identityProfileByCode"}, allEntries = true)
    public UserProfileModel create(String identityCode, UUID accountId) {
        if (profiles.existsById(identityCode) || profiles.findByAccountId(accountId).isPresent()) {
            throw new IllegalArgumentException("A profile already exists for this account or identity code.");
        }
        return profiles.save(new UserProfileModel(identityCode, accountId));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {"identityProfileByAccount", "identityProfileByCode"}, allEntries = true)
    public UserProfileModel update(String identityCode, UUID accountId, UserProfileModel.ProfileUpdate update) {
        UserProfileModel profile = profiles.findById(identityCode).orElseThrow(() -> new IllegalArgumentException("Profile was not found."));
        if (!profile.getAccountId().equals(accountId)) {
            throw new IllegalArgumentException("Profile was not found.");
        }
        profile.update(update);
        return profiles.save(profile);
    }
}
