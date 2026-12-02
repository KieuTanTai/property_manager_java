package com.example.premise.application;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PremiseApplicationSupport {
    private PremiseApplicationSupport() {
    }

    static void requireId(UUID id, String message) {
        if (id == null || id.equals(new UUID(0, 0))) {
            throw badRequest(message);
        }
    }

    static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    static String optionalText(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return com.example.shared.model.helper.ModelFieldGuard.required(value, maxLength, fieldName);
    }
}
