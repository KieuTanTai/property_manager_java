package com.example.identity.presentation.controller;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.application.usecase.UserProfileUseCase;
import com.example.identity.models.profile.UserProfileModel;
import com.example.identity.presentation.record.profile.RecordProfileResponse;
import com.example.identity.security.AuthenticatedGatewayRequest;
import com.example.shared.model.helper.ImageDataUriGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/profile/profile")
public class ProfileController {

    private final UserProfileUseCase profiles;
    private final IMappingHelper mapper;
    private final AuthenticatedGatewayRequest authenticatedGatewayRequest;

    public ProfileController(UserProfileUseCase profiles, IMappingHelper mapper,
            AuthenticatedGatewayRequest authenticatedGatewayRequest) {
        this.profiles = profiles;
        this.mapper = mapper;
        this.authenticatedGatewayRequest = authenticatedGatewayRequest;
    }

    @GetMapping
    public ResponseEntity<?> get(@RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) String identityCode) {
        if (accountId == null && (identityCode == null || !identityCode.matches("\\d{12}"))) {
            return bad("A valid account id or 12-digit identity code is required.");
        }
        try {
            UserProfileModel profile = accountId != null ? profiles.getByAccountId(accountId) : profiles.getByIdentityCode(identityCode);
            return ResponseEntity.ok(mapper.mapProfileResponse(profile));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(404).body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody CreateProfileRequest request, HttpServletRequest httpRequest) {
        if (!canManageProfile(httpRequest, request.accountId())) {
            return bad("You are not authorized to create a profile for this account.");
        }
        if (request.accountId() == null || request.identityCode() == null || !request.identityCode().matches("\\d{12}")) {
            return bad("A valid account id and 12-digit identity code are required.");
        }
        try {
            return ResponseEntity.ok(mapper.mapProfileResponse(profiles.create(request.identityCode(), request.accountId())));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PutMapping("/update")
    public ResponseEntity<?> update(@RequestBody UpdateProfileRequest request, HttpServletRequest httpRequest) {
        if (!canManageProfile(httpRequest, request.accountId())) {
            return bad("You are not authorized to update this profile.");
        }
        if (request.identityCode() == null || !request.identityCode().matches("\\d{12}") || request.accountId() == null) {
            return bad("A valid identity code and account id are required.");
        }
        if (max(request.firstName(), 30) || max(request.lastName(), 30) || max(request.phoneNumber(), 50) || max(request.address(), 255) || !validGender(request.userGender())) {
            return bad("One or more profile fields are invalid.");
        }
        if (request.dateOfBirth() != null && (request.dateOfBirth().isAfter(LocalDate.now()) || request.dateOfBirth().isBefore(LocalDate.now().minusYears(100)) || request.dateOfBirth().isAfter(LocalDate.now().minusYears(18)))) {
            return bad("Date of birth must be at least 18 years ago and within the last 100 years.");
        }
        String phone = normalizePhone(request.phoneNumber());
        if (request.phoneNumber() != null && !request.phoneNumber().isBlank() && phone == null) {
            return bad("Phone number format is invalid.");
        }
        if (!validAvatar(request.avatarUrl())) {
            return bad("Avatar data is invalid.");
        }
        var command = new UserProfileModel.ProfileUpdate(request.firstName(), request.lastName(), request.dateOfBirth(), request.userGender(), phone, request.address(), request.avatarUrl());
        try {
            return ResponseEntity.ok(mapper.mapProfileResponse(profiles.update(request.identityCode(), request.accountId(), command)));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    private static boolean max(String value, int length) {
        return value != null && value.length() > length;
    }

    private boolean canManageProfile(HttpServletRequest request, UUID targetAccountId) {
        return targetAccountId != null
                && authenticatedGatewayRequest.resolve(request)
                        .map(identity -> identity.accountId().equals(targetAccountId)
                                || identity.roles().contains("ADMIN"))
                        .orElse(false);
    }

    private static boolean validGender(String gender) {
        return gender == null || Set.of("Unspecified", "Male", "Female").contains(gender);
    }

    private static boolean validAvatar(String value) {
        try {
            ImageDataUriGuard.optionalAvatar(value, "avatarUrl");
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static String normalizePhone(String value) {
        if (value == null || value.isBlank()) {
            return value;
        
        }String cleaned = value.replaceAll("[^\\d+]", "");
        if (cleaned.startsWith("+84")) {
            cleaned = "0" + cleaned.substring(3); 
        }else if (cleaned.startsWith("84") && cleaned.length() == 11) {
            cleaned = "0" + cleaned.substring(2);
        }
        return cleaned.matches("^(03|05|07|08|09)\\d{8}$") ? cleaned : null;
    }

    private static ResponseEntity<Map<String, String>> bad(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    public record CreateProfileRequest(UUID accountId, String identityCode) {}

    public record UpdateProfileRequest(String identityCode, UUID accountId, String firstName, String lastName, LocalDate dateOfBirth, String phoneNumber, String address, String avatarUrl, String userGender) {}
}
