package com.example.identity.application.service;

import com.example.identity.application.usecase.UserProfileUseCase;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.repository.ProfileRepository;
import com.example.shared.storage.CloudinaryImageStorage;
import com.example.shared.model.helper.ImageDataUriGuard;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import java.util.UUID;

@Service
public class UserProfileService implements UserProfileUseCase {

    private final ProfileRepository profiles;
    private final CloudinaryImageStorage imageStorage;

    public UserProfileService(ProfileRepository profiles) {
        this(profiles, null);
    }

    @Autowired
    public UserProfileService(ProfileRepository profiles, CloudinaryImageStorage imageStorage) {
        this.profiles = profiles;
        this.imageStorage = imageStorage;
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
        String previousAvatar = profile.getAvatarUrl();
        String avatarUrl = update.avatarUrl();
        if (imageStorage != null) {
            avatarUrl = imageStorage.storeOptional(avatarUrl, "avatars", 200 * 1024, "avatarUrl");
        } else if (avatarUrl != null && !avatarUrl.isBlank()) {
            avatarUrl = ImageDataUriGuard.optionalAvatar(avatarUrl, "avatarUrl");
        }
        profile.update(new UserProfileModel.ProfileUpdate(update.firstName(), update.lastName(),
                update.dateOfBirth(), update.userGender(), update.phoneNumber(), update.address(), avatarUrl));
        if (imageStorage != null && !java.util.Objects.equals(previousAvatar, avatarUrl)) {
            imageStorage.deleteAfterCommit(previousAvatar);
        }
        return profiles.save(profile);
    }
}
