package com.example.contract.presentation.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ContactDto(
        UUID contactInfoId,
        String contactInfoEmail,
        String contactInfoPhone,
        String contactInfoAddress,
        String contactSocialLink,
        LocalDateTime contactInfoCreatedAt,
        LocalDateTime contactInfoUpdatedAt) {
}
