package com.example.identity.interfaces.credentials;

import com.example.identity.models.account.AccountModel;

public interface IJwtTokenService {

    String generateAccessToken(AccountModel account);
}
