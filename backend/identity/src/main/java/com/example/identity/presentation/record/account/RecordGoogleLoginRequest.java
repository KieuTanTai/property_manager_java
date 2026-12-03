package com.example.identity.presentation.record.account;

import jakarta.validation.constraints.NotBlank;

public record RecordGoogleLoginRequest(@NotBlank String credential) {}
