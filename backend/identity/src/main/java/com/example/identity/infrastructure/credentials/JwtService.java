package com.example.identity.infrastructure.credentials;

import com.example.identity.models.account.AccountModel;
import com.example.identity.interfaces.credentials.IJwtAccessTokenValidator;
import com.example.identity.interfaces.credentials.IJwtTokenService;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JwtService implements IJwtTokenService, IJwtAccessTokenValidator {

    private final String issuer, audience;
    private final int expirationHours, rotationHours, graceHours, version;
    private final ObjectMapper mapper;
    private final Map<String, SigningKey> keys = new ConcurrentHashMap<>();
    private volatile SigningKey currentKey;

    public JwtService(ObjectMapper mapper,
            @Value("${identity.jwt.issuer:https://localhost:7048}") String issuer,
            @Value("${identity.jwt.audience:frontend}") String audience,
            @Value("${identity.jwt.expiration-hours:12}") int expirationHours,
            @Value("${identity.jwt.key-rotation-hours:12}") int rotationHours,
            @Value("${identity.jwt.retired-key-grace-hours:1}") int graceHours,
            @Value("${identity.jwt.version:1}") int version) {
        this.mapper = mapper;
        this.issuer = issuer;
        this.audience = audience;
        this.expirationHours = expirationHours;
        this.rotationHours = rotationHours;
        this.graceHours = graceHours;
        this.version = version;
        rotateIfRequired(Instant.now());
    }

    @Override
    public String generateAccessToken(AccountModel account) {
        try {
            Instant now = Instant.now();
            SigningKey key = rotateIfRequired(now);
            Map<String, Object> header = Map.of("alg", "RS256", "typ", "JWT", "kid", key.id());
            List<String> roles = account.getRoles().stream().map(r -> r.getCode()).toList();
            List<String> rolePermissions = account.getRoles().stream()
                    .flatMap(r -> r.getPermissions().stream())
                    .map(p -> p.getCode())
                    .toList();
            List<String> extra = account.getAdditionalPermissions().stream().map(p -> p.getCode()).toList();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("iss", issuer);
            body.put("aud", audience);
            body.put("sub", account.getAccountId().toString());
            body.put("jti", UUID.randomUUID().toString());
            body.put("iat", now.getEpochSecond());
            body.put("exp", now.plusSeconds(expirationHours * 3600L).getEpochSecond());
            body.put("version", version);
            body.put("roles", roles);
            Set<String> seenPermissions = new HashSet<>();
            List<String> permissions = java.util.stream.Stream.concat(rolePermissions.stream(), extra.stream())
                    .filter(permission -> seenPermissions.add(permission.toLowerCase(Locale.ROOT)))
                    .toList();
            body.put("permissions", permissions);
            String unsigned = encode(mapper.writeValueAsBytes(header)) + "." + encode(mapper.writeValueAsBytes(body));
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(key.pair().getPrivate());
            signer.update(unsigned.getBytes(StandardCharsets.US_ASCII));
            return unsigned + "." + encode(signer.sign());
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create access token", ex);
        }
    }

    @Override
    public boolean isValid(String token) {
        try {
            if (token == null || token.isBlank()) {
                return false;
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return false;
            }
            Map<?, ?> header = mapper.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
            Map<?, ?> claims = mapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            Object suppliedKeyId = header.get("kid");
            if (!(suppliedKeyId instanceof String keyId) || keyId.isBlank()
                    || !"RS256".equals(header.get("alg"))) {
                return false;
            }
            SigningKey key = rotateIfRequired(Instant.now());
            key = keys.get(keyId);
            Instant now = Instant.now();
            if (key == null || !key.verifyUntil().isAfter(now)) {
                return false;
            }
            if (!issuer.equals(claims.get("iss")) || !audienceMatches(claims.get("aud"))) {
                return false;
            }
            Object exp = claims.get("exp");
            if (!(exp instanceof Number n) || now.getEpochSecond() >= n.longValue() + 60) {
                return false;
            }
            Object notBefore = claims.get("nbf");
            if (notBefore != null
                    && (!(notBefore instanceof Number nbf) || now.getEpochSecond() + 60 < nbf.longValue())) {
                return false;
            }
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify((RSAPublicKey) key.pair().getPublic());
            verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            return verifier.verify(Base64.getUrlDecoder().decode(parts[2]));
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean audienceMatches(Object value) {
        return value instanceof String s ? audience.equals(s) : value instanceof Collection<?> c && c.contains(audience);
    }

    private synchronized SigningKey rotateIfRequired(Instant now) {
        if (currentKey != null && now.isBefore(currentKey.signUntil())) {
            return currentKey;
        }
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(3072);
            KeyPair pair = generator.generateKeyPair();
            SigningKey key = new SigningKey(UUID.randomUUID().toString().replace("-", ""), pair,
                    now.plusSeconds(Math.max(1, rotationHours) * 3600L),
                    now.plusSeconds((Math.max(1, rotationHours) + Math.max(1, expirationHours) + Math.max(0, graceHours)) * 3600L));
            keys.put(key.id(), key);
            currentKey = key;
            keys.values().removeIf(existing -> existing != key && !existing.verifyUntil().isAfter(now));
            return key;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot rotate JWT signing key", ex);
        }
    }

    private record SigningKey(String id, KeyPair pair, Instant signUntil, Instant verifyUntil) {}

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
