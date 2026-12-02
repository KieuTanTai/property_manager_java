package com.example.identity.infrastructure.persistence.repository;

import com.example.identity.models.profile.UserProfileModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository extends JpaRepository<UserProfileModel,String> {
    Optional<UserProfileModel> findByAccountId(UUID accountId);
}
