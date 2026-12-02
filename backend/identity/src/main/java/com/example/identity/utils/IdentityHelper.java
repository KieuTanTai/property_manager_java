package com.example.identity.utils;

import com.example.identity.interfaces.IIdentityHelper;
import com.example.identity.infrastructure.credentials.DotNetPasswordHasher;
import com.example.identity.infrastructure.configuration.IdentityRulesProperties;
import org.springframework.stereotype.Component;

@Component
public class IdentityHelper implements IIdentityHelper {

    private final DotNetPasswordHasher passwordHasher;
    private final IdentityRulesProperties rules;

    public IdentityHelper(DotNetPasswordHasher passwordHasher, IdentityRulesProperties rules) {
        this.passwordHasher = passwordHasher;
        this.rules = rules;
    }

    @Override
    public boolean isEmailValid(String email) {
        return email != null && email.length() <= 255 && email.matches(rules.getEmailRegex());
    }

    @Override
    public boolean isPasswordValid(String password) {
        return password != null && password.length() >= rules.getMinPasswordLength() && password.length() <= rules.getMaxPasswordLength()
                && (!rules.isRequireUppercase() || password.matches("(?s).*\\p{Lu}.*")) && (!rules.isRequireLowercase() || password.matches("(?s).*\\p{Ll}.*"))
                && (!rules.isRequireDigit() || password.matches("(?s).*\\d.*")) && (!rules.isRequireSpecialCharacter() || password.matches("(?s).*\\p{P}.*"));
    }

    @Override
    public String getHashPassword(String password) {
        return passwordHasher.hash(password);
    }

    @Override
    public boolean verifyPassword(String password, String encodedHash) {
        return passwordHasher.matches(password, encodedHash);
    }
}
