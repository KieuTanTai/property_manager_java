package com.example.identity.presentation.record.profile;

import java.time.LocalDate;
import java.util.UUID;

public record RecordProfileResponse(String identityCode, UUID accountId, String firstName, String lastName,
        String phoneNumber, String address, String avatarUrl,
        LocalDate dateOfBirth, String gender) {}
