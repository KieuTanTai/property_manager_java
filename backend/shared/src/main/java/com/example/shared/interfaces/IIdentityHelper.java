package com.example.shared.interfaces;

public interface IIdentityHelper<T> {

    boolean isEmailValid(String email);

    boolean isPhoneNumberValid(String phoneNumber);

    boolean isPasswordValid(String password);

    String getHashPassword(T account, String password);

    boolean verifyPassword(T account, String password, String hash);

    ValidationResult validateEmailAndPassword(String email, String password);

    record ValidationResult(boolean valid, String message) {

    }
}
