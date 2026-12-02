package com.example.premise.application;

import com.example.shared.enums.EPremiseStatus;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class PremiseStatusParser {
    private PremiseStatusParser() {
    }

    public static EPremiseStatus parse(String value) {
        if (value != null) {
            for (EPremiseStatus status : EPremiseStatus.values()) {
                if (status.name().equalsIgnoreCase(value)
                        || status.name().toLowerCase(Locale.ROOT).equals(value.toLowerCase(Locale.ROOT))) {
                    return status;
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Premise status is invalid.");
    }
}
