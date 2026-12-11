package com.example.chatbot.api;

import com.example.chatbot.consultation.PremiseRagService;
import com.example.chatbot.consultation.PremiseCacheWarmer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("chatbot")
@RequestMapping("/api/internal/premises/cache")
public class InternalPremiseCacheController {

    private final PremiseRagService premiseRag;
    private final PremiseCacheWarmer cacheWarmer;
    private final String internalApiKey;

    public InternalPremiseCacheController(
            PremiseRagService premiseRag,
            PremiseCacheWarmer cacheWarmer,
            @Value("${internal-api.key:}") String internalApiKey) {
        this.premiseRag = premiseRag;
        this.cacheWarmer = cacheWarmer;
        this.internalApiKey = internalApiKey;
    }

    @PostMapping({"/invalidate", "/invalidate/"})
    public ResponseEntity<?> invalidate(
            @RequestHeader(value = "X-Internal-Api-Key", required = false) String providedKey,
            @RequestBody(required = false) Map<String, Object> body) {
        if (!isAuthorized(providedKey)) return unauthorized();
        Object ids = body == null ? null : body.get("premiseIds");
        if (!(ids instanceof List<?> premiseIds)
                || premiseIds.stream().anyMatch(value -> !(value instanceof String))) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", "INVALID_PREMISE_IDS", "error", "premiseIds must be a list of UUID strings."));
        }
        premiseRag.removePremisesFromCache(premiseIds.stream().map(String.class::cast).toList());
        return ResponseEntity.noContent().build();
    }

    @PostMapping({"/replace", "/replace/"})
    public ResponseEntity<?> replace(
            @RequestHeader(value = "X-Internal-Api-Key", required = false) String providedKey,
            @RequestBody(required = false) Map<String, Object> body) {
        if (!isAuthorized(providedKey)) return unauthorized();
        Object source = body == null ? null : body.get("premises");
        if (!(source instanceof List<?> premises)
                || premises.stream().anyMatch(value -> !(value instanceof Map<?, ?>))) {
            return ResponseEntity.badRequest().body(Map.of(
                    "code", "INVALID_PREMISES", "error", "premises must be a list of premise objects."));
        }
        int cachedCount = premiseRag.replacePremisesInCache(premises);
        cacheWarmer.warm();
        return ResponseEntity.ok(Map.of("cachedPremises", cachedCount));
    }

    private boolean isAuthorized(String providedKey) {
        return internalApiKey != null && !internalApiKey.isBlank() && providedKey != null
                && MessageDigest.isEqual(
                        internalApiKey.getBytes(StandardCharsets.UTF_8),
                        providedKey.strip().getBytes(StandardCharsets.UTF_8));
    }

    private static ResponseEntity<Map<String, String>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("code", "INVALID_INTERNAL_API_KEY", "error", "Internal API key is invalid."));
    }
}
