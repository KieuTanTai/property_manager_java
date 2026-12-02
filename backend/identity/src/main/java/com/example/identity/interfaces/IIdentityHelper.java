package com.example.identity.interfaces;

public interface IIdentityHelper {

    boolean isEmailValid(String email);

    boolean isPasswordValid(String password);

    String getHashPassword(String password);

    boolean verifyPassword(String password, String encodedHash);
}
