package com.example.identity.infrastructure.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "identity.rules")
public class IdentityRulesProperties {

    private int minPasswordLength = 6;
    private int maxPasswordLength = 50;
    private boolean requireUppercase = true;
    private boolean requireLowercase = true;
    private boolean requireDigit = true;
    private boolean requireSpecialCharacter = true;
    private String emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    public int getMinPasswordLength() {
        return minPasswordLength;
    }

    public void setMinPasswordLength(int value) {
        minPasswordLength = value;
    }

    public int getMaxPasswordLength() {
        return maxPasswordLength;
    }

    public void setMaxPasswordLength(int value) {
        maxPasswordLength = value;
    }

    public boolean isRequireUppercase() {
        return requireUppercase;
    }

    public void setRequireUppercase(boolean value) {
        requireUppercase = value;
    }

    public boolean isRequireLowercase() {
        return requireLowercase;
    }

    public void setRequireLowercase(boolean value) {
        requireLowercase = value;
    }

    public boolean isRequireDigit() {
        return requireDigit;
    }

    public void setRequireDigit(boolean value) {
        requireDigit = value;
    }

    public boolean isRequireSpecialCharacter() {
        return requireSpecialCharacter;
    }

    public void setRequireSpecialCharacter(boolean value) {
        requireSpecialCharacter = value;
    }

    public String getEmailRegex() {
        return emailRegex;
    }

    public void setEmailRegex(String value) {
        emailRegex = value;
    }
}
