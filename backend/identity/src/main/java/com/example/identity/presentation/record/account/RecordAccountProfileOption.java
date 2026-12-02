package com.example.identity.presentation.record.account;

import com.example.identity.presentation.record.profile.RecordProfileResponse;
import java.util.UUID;

public record RecordAccountProfileOption(UUID accountId, String accountEmail, RecordProfileResponse userProfile) {}
