package com.example.identity.interfaces.credentials;

public interface IGoogleIdentityTokenValidator {
    GoogleIdentity validate(String idToken);
}
