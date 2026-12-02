package com.example.identity.presentation.record.account;

import java.util.UUID;

public record RecordAccountUpdateRequest(UUID accountId,String accountEmail,String accountPassword,boolean accountIsActive){}
