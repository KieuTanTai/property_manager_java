package com.example.identity.interfaces.credentials;

public interface IJwtAccessTokenValidator {

    boolean isValid(String accessToken);
}
