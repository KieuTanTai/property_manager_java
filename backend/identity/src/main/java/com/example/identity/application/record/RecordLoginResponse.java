package com.example.identity.application.record;

import com.example.shared.persistence.record.auth.RecordAuthResponse;
import com.example.identity.presentation.record.profile.RecordProfileResponse;

public record RecordLoginResponse(RecordAuthResponse account, RecordProfileResponse profile, String accessToken,
        boolean hasPassword) {}
