package com.example.shared.persistence.record.auth;

import jakarta.validation.constraints.NotBlank;

public record RecordInternalTokenAuthorizationRequest(@NotBlank String accessToken) { }
