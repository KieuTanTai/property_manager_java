package com.example.shared.model.helper;

import com.example.shared.interfaces.IIdentityHelper;
import com.example.shared.interfaces.IPasswordHasher;
import java.util.regex.Pattern;

public final class IdentityHelper<T> implements IIdentityHelper<T> {

    private final IdentityRulesModel rules;
    private final IPasswordHasher<T> hasher;

    public IdentityHelper(IdentityRulesModel rules, IPasswordHasher<T> hasher) {
        this.rules = rules;
        this.hasher = hasher;
    }

    @Override
    public boolean isEmailValid(String email) {
        return matches(email, rules.getRegexForEmail());
    }

    @Override
    public boolean isPhoneNumberValid(String phone) {
        return matches(phone, rules.getRegexForPhoneNumber());
    }

    @Override
    public boolean isPasswordValid(String password) {
        if (password == null || password.isBlank() || password.length() < rules.getMinPasswordLength()
                || password.length() > rules.getMaxPasswordLength()) {
            return false;
        }
        if (rules.isRequireDigit() && password.chars().noneMatch(Character::isDigit)) {
            return false;
        }
        if (rules.isRequireUppercase() && password.chars().noneMatch(Character::isUpperCase)) {
            return false;
        }
        if (rules.isRequireLowercase() && password.chars().noneMatch(Character::isLowerCase)) {
            return false;
        }
        return !rules.isRequiredSpecialCharacter() || password.codePoints().anyMatch(code -> {
            int type = Character.getType(code);
            return type == Character.CONNECTOR_PUNCTUATION || type == Character.DASH_PUNCTUATION
                    || type == Character.START_PUNCTUATION || type == Character.END_PUNCTUATION
                    || type == Character.OTHER_PUNCTUATION || type == Character.INITIAL_QUOTE_PUNCTUATION
                    || type == Character.FINAL_QUOTE_PUNCTUATION;
        });
    }

    @Override
    public String getHashPassword(T account, String password) {
        return hasher.hash(account, password);
    }

    @Override
    public boolean verifyPassword(T account, String password, String hash) {
        return hasher.verify(account, password, hash);
    }

    @Override
    public ValidationResult validateEmailAndPassword(String email, String password) {
        if (email == null || email.isBlank()) {
            return new ValidationResult(false, "Email is required.");
        }
        if (password == null || password.isBlank()) {
            return new ValidationResult(false, "Password is required.");
        }
        return new ValidationResult(true, "");
    }

    private static boolean matches(String value, String regex) {
        return value != null && !value.isBlank() && regex != null && !regex.isBlank() && Pattern.matches(regex, value);
    }
}
