package com.example.shared.model.helper;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "account-rules")
public class IdentityRulesModel {

    private int maxPasswordLength = 50;
    private int minPasswordLength = 6;
    private boolean requireUppercase = true;
    private boolean requireLowercase = true;
    private boolean requireDigit = true;
    private boolean requiredSpecialCharacter = true;
    private String regexForEmail = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private String regexForPhoneNumber = "^0[235789]\\d{8}$";

    public int getMaxPasswordLength() {
        return maxPasswordLength;
    }

    public void setMaxPasswordLength(int v) {
        maxPasswordLength = v;
    }

    public int getMinPasswordLength() {
        return minPasswordLength;
    }

    public void setMinPasswordLength(int v) {
        minPasswordLength = v;
    }

    public boolean isRequireUppercase() {
        return requireUppercase;
    }

    public void setRequireUppercase(boolean v) {
        requireUppercase = v;
    }

    public boolean isRequireLowercase() {
        return requireLowercase;
    }

    public void setRequireLowercase(boolean v) {
        requireLowercase = v;
    }

    public boolean isRequireDigit() {
        return requireDigit;
    }

    public void setRequireDigit(boolean v) {
        requireDigit = v;
    }

    public boolean isRequiredSpecialCharacter() {
        return requiredSpecialCharacter;
    }

    public void setRequiredSpecialCharacter(boolean v) {
        requiredSpecialCharacter = v;
    }

    public String getRegexForEmail() {
        return regexForEmail;
    }

    public void setRegexForEmail(String v) {
        regexForEmail = v;
    }

    public String getRegexForPhoneNumber() {
        return regexForPhoneNumber;
    }

    public void setRegexForPhoneNumber(String v) {
        regexForPhoneNumber = v;
    }
}
