package com.example.identity.infrastructure.repository;

import com.example.identity.interfaces.repository.IProfileRepository;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.infrastructure.persistence.repository.ProfileRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProfileRepositoryAdapter implements IProfileRepository {

    private final ProfileRepository jpaRepository;

    public ProfileRepositoryAdapter(ProfileRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<UserProfileModel> findByAccountId(UUID accountId) {
        return jpaRepository.findByAccountId(accountId);
    }

    @Override
    public Optional<UserProfileModel> findById(String identityCode) {
        return jpaRepository.findById(identityCode);
    }

    @Override
    public boolean existsById(String identityCode) {
        return jpaRepository.existsById(identityCode);
    }

    @Override
    public UserProfileModel save(UserProfileModel profile) {
        return jpaRepository.save(profile);
    }
}
