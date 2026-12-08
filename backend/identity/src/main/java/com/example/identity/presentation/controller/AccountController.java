package com.example.identity.presentation.controller;

import com.example.identity.interfaces.IMappingHelper;
import com.example.identity.application.usecase.AccountUseCase;
import com.example.identity.application.usecase.UserProfileUseCase;
import com.example.identity.models.account.AccountModel;
import com.example.identity.presentation.record.account.RecordAccountResponse;
import com.example.identity.presentation.record.account.RecordAccountProfileOption;
import com.example.identity.presentation.record.account.RecordAccountUpdateRequest;
import com.example.identity.security.AuthenticatedGatewayRequest;
import jakarta.servlet.http.HttpServletRequest;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountUseCase accounts;
    private final UserProfileUseCase profiles;
    private final IMappingHelper mapper;
    private final AuthenticatedGatewayRequest authenticatedGatewayRequest;

    public AccountController(AccountUseCase accounts, UserProfileUseCase profiles, IMappingHelper mapper,
            AuthenticatedGatewayRequest authenticatedGatewayRequest) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.mapper = mapper;
        this.authenticatedGatewayRequest = authenticatedGatewayRequest;
    }

    @GetMapping("/email")
    public ResponseEntity<?> byEmail(@RequestParam String email) {
        if (!validEmail(email)) {
            return bad("A valid email is required.");
        }
        return accounts.getAccountByEmail(email.trim()).<ResponseEntity<?>>map(a -> ResponseEntity.ok(mapper.mapAuthResponse(a))).orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Account not found.")));
    }

    @GetMapping("/analytics")
    public ResponseEntity<?> analytics(@RequestParam(required = false) UUID cursor, @RequestParam(defaultValue = "5") int pageSize, @RequestParam(defaultValue = "true") boolean isGetProfile) {
        if (pageSize <= 0) {
            return bad("Page size must be greater than 0.");
        }
        return page(cursor, pageSize, null, isGetProfile);
    }

    @GetMapping("/status")
    public ResponseEntity<?> byStatus(@RequestParam boolean isActive, @RequestParam(required = false) UUID cursor, @RequestParam(defaultValue = "5") int pageSize) {
        if (pageSize <= 0) {
            return bad("Page size must be greater than 0.");
        }
        return page(cursor, pageSize, isActive, true);
    }

    @GetMapping("/role")
    public ResponseEntity<?> byRole(@RequestParam String roleCode) {
        if (roleCode == null || Arrays.stream(com.example.shared.enums.ESystemRoleCode.values())
                .noneMatch(role -> role.name().equalsIgnoreCase(roleCode.trim()))) {
            return bad("Role code is invalid.");
        }
        List<RecordAccountProfileOption> result = accounts.getAccountsByRoleCode(roleCode).stream()
                .map(a -> new RecordAccountProfileOption(a.getAccountId(), a.getEmail(), profiles.getByAccountIdOptional(a.getAccountId()).map(mapper::mapProfileResponse).orElse(null))).toList();
        return result.isEmpty() ? ResponseEntity.status(404).body(Map.of("error", "No accounts found.")) : ResponseEntity.ok(result);
    }

    @PutMapping("/password/change")
    public ResponseEntity<?> changePassword(@RequestBody PasswordChange request, HttpServletRequest httpRequest) {
        if (request == null || !validEmail(request.email())) {
            return bad("A valid email is required.");
        }
        var authenticatedIdentity = authenticatedGatewayRequest.resolve(httpRequest);
        if (authenticatedIdentity.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Authenticated account identity could not be established."));
        }
        var account = accounts.getAccountByEmail(request.email());
        if (account.isEmpty() || !account.get().getAccountId().equals(authenticatedIdentity.get().accountId())) {
            return ResponseEntity.status(403).body(Map.of("error", "Account does not match the authenticated identity."));
        }
        try {
            return ResponseEntity.ok(accounts.changePassword(request.email(), request.oldPassword(), request.newPassword()));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PutMapping("/active")
    public ResponseEntity<?> activate(@RequestBody String email) {
        try {
            return ResponseEntity.ok(accounts.activateAccount(email));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PutMapping("/update-range")
    public ResponseEntity<?> updateRange(@RequestBody List<RecordAccountUpdateRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return bad("Account updates are required.");
        }
        List<AccountUseCase.AccountUpdate> updates = requests.stream().map(request ->
                new AccountUseCase.AccountUpdate(request.accountId(), request.accountEmail(),
                        request.accountPassword(), request.accountGoogleId(), request.accountIsActive())).toList();
        try {
            return ResponseEntity.ok(accounts.updateRange(updates));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> deactivate(@RequestBody InactiveRequest request) {
        if (!Objects.equals(request.password(), request.confirmPassword())) {
            return bad("A valid email and matching passwords are required.");
        }
        try {
            return ResponseEntity.ok(accounts.deactivateAccount(request.email(), request.password()));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @DeleteMapping("/delete/{accountId}")
    public ResponseEntity<?> adminDeactivate(@PathVariable UUID accountId) {
        try {
            return ResponseEntity.ok(accounts.deactivateAccountByAdmin(accountId));
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestParam String email) {
        return bad("Logout operation is not implemented.");
    }

    private ResponseEntity<?> page(UUID cursor, int pageSize, Boolean active, boolean includeProfile) {
        RecordBaseCursorPage<AccountModel> page;
        try {
            page = accounts.getPage(cursor, pageSize, active);
        } catch (IllegalArgumentException ex) {
            return bad(ex.getMessage());
        }
        List<AccountModel> selected = page.items();
        if (selected.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "No accounts found."));
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", selected.stream().map(account -> {
            var auth = mapper.mapAuthResponse(account);
            var profile = includeProfile ? profiles.getByAccountIdOptional(account.getAccountId())
                    .map(mapper::mapProfileResponse)
                    .orElse(null) : null;
            return new RecordAccountResponse(auth.accountId(), auth.email(), auth.isActive(), auth.roleCodes(),
                    auth.rolePermissionCodes(), auth.additionalPermissionCodes(), auth.accountCreatedAt(),
                    auth.accountUpdatedAt(), profile);
        }).toList());
        response.put("nextCursor", page.nextCursor());
        response.put("isHasMore", page.isHasMore());
        return ResponseEntity.ok(response);
    }

    private static boolean validEmail(String email) {
        return email != null && email.length() <= 255 && email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    private static ResponseEntity<Map<String, String>> bad(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    public record PasswordChange(String email, String oldPassword, String newPassword) {}

    public record InactiveRequest(String email, String password, String confirmPassword) {}
}
