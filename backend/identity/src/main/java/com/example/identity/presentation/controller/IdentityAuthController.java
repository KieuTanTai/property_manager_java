package com.example.identity.presentation.controller;

import com.example.identity.application.record.RecordLoginResponse;
import com.example.identity.application.usecase.AccountUseCase;
import com.example.identity.interfaces.credentials.IJwtAccessTokenValidator;
import com.example.identity.presentation.record.account.RecordGoogleLoginRequest;
import com.example.shared.persistence.record.auth.RecordAuthRequest;
import com.example.shared.persistence.record.auth.RecordAuthResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.security.MessageDigest;
import java.util.Map;
import java.util.UUID;

@RestController
public class IdentityAuthController {

    private static final String SESSION_INSTANCE = UUID.randomUUID().toString().replace("-", "");
    private final AccountUseCase accountApplication;
    private final IJwtAccessTokenValidator tokenValidator;
    private final String internalGatewayKey;

    public IdentityAuthController(AccountUseCase accountApplication,
            IJwtAccessTokenValidator tokenValidator,
            @Value("${identity.internal-gateway-key:}") String internalGatewayKey) {
        this.accountApplication = accountApplication;
        this.tokenValidator = tokenValidator;
        this.internalGatewayKey = internalGatewayKey;
    }

    @PostMapping("/api/account/register")
    public ResponseEntity<?> register(@Valid @RequestBody RecordAuthRequest request) {
        try {
            RecordAuthResponse account = accountApplication.register(request.email(), request.password());
            return ResponseEntity.ok(account);
        } catch (IllegalArgumentException ex) {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/api/account/login")
    public ResponseEntity<?> login(@Valid @RequestBody RecordAuthRequest request) {
        try {
            RecordLoginResponse response = accountApplication.login(request.email(), request.password());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return badRequest(ex.getMessage());
        }
    }

    @PostMapping("/api/account/login/google")
    public ResponseEntity<?> loginWithGoogle(@Valid @RequestBody RecordGoogleLoginRequest request) {
        try {
            return ResponseEntity.ok(accountApplication.loginWithGoogle(request.credential()));
        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", ex.getMessage() == null ? "Google credential is invalid." : ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return badRequest(ex.getMessage());
        }
    }

    @GetMapping("/api/account/session-instance")
    public ResponseEntity<?> sessionInstance() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("sessionInstanceId", SESSION_INSTANCE));
    }

    @PostMapping("/internal/auth/authorize")
    public ResponseEntity<Void> authorize(@RequestBody InternalAuthorizationRequest request,
            @RequestHeader(value = "X-Internal-Gateway-Key", required = false) String suppliedKey) {
        if (!matchesKey(suppliedKey)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if (request.accessToken() == null || !tokenValidator.isValid(request.accessToken())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/internal/accounts/{accountId}/email")
    public ResponseEntity<?> getInternalAccountEmail(@PathVariable UUID accountId,
            @RequestHeader(value = "X-Internal-Gateway-Key", required = false) String suppliedKey) {
        if (!matchesKey(suppliedKey)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return accountApplication.getAccountById(accountId)
                .<ResponseEntity<?>>map(account -> ResponseEntity.ok(Map.of("email", account.getEmail())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private boolean matchesKey(String supplied) {
        if (internalGatewayKey.isBlank() || supplied == null) {
            return false;
        }
        return MessageDigest.isEqual(internalGatewayKey.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static ResponseEntity<Map<String, String>> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message == null ? "Request is invalid." : message));
    }

    public record InternalAuthorizationRequest(String accessToken) {}
}
