package com.example.gateway.application.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.*;

@Service
public class ModuleProxyService {

    private static final Set<String> HOP_HEADERS = Set.of("connection", "keep-alive", "proxy-authenticate",
            "proxy-authorization", "te", "trailer", "transfer-encoding", "upgrade", "host", "content-length");
    private final RestTemplate client;
    private final ObjectMapper mapper;
    private final GatewayRequestAuthorization requestAuthorization;
    private final String identityUrl;
    private final String contractUrl;
    private final String premiseUrl;
    private final String ticketUrl;
    private final String paymentUrl;
    private final String internalKey;

    public ModuleProxyService(ObjectMapper mapper,
            GatewayRequestAuthorization requestAuthorization,
            @Value("${gateway.modules.identity}") String identityUrl,
            @Value("${gateway.modules.contract}") String contractUrl,
            @Value("${gateway.modules.premise}") String premiseUrl,
            @Value("${gateway.modules.ticket-notification}") String ticketUrl,
            @Value("${gateway.modules.payment}") String paymentUrl,
            @Value("${gateway.internal-api-key:}") String internalKey,
            @Value("${gateway.request-timeout-seconds:60}") int timeoutSeconds) {
        this.mapper = mapper;
        this.requestAuthorization = requestAuthorization;
        this.identityUrl = identityUrl;
        this.contractUrl = contractUrl;
        this.premiseUrl = premiseUrl;
        this.ticketUrl = ticketUrl;
        this.paymentUrl = paymentUrl;
        this.internalKey = internalKey;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.client = new RestTemplate(factory);
        this.client.setErrorHandler(new org.springframework.web.client.ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }

            @Override
            public void handleError(URI url, HttpMethod method, ClientHttpResponse response) {
            }
        });
    }

    public ResponseEntity<byte[]> forward(HttpServletRequest incoming) throws IOException {
        String path = incoming.getRequestURI().substring(incoming.getContextPath().length());
        byte[] requestBody = null;
        if (!isPublic(incoming.getMethod(), path)) {
            String token = bearer(incoming.getHeader(HttpHeaders.AUTHORIZATION));
            if (token == null) {
                token = incoming.getParameter("access_token");
            }
            if (token == null || token.isBlank()) {
                return json(HttpStatus.UNAUTHORIZED, "Bearer access token is required.");
            }
            HttpStatusCode authStatus = authorize(token);
            if (authStatus == null) {
                return json(HttpStatus.SERVICE_UNAVAILABLE, "Identity module is unavailable.");
            }
            if (authStatus.value() == 403) {
                return json(HttpStatus.SERVICE_UNAVAILABLE, "Gateway and Identity internal API keys do not match.");
            }
            if (authStatus.value() != 204) {
                return json(HttpStatus.UNAUTHORIZED, "Access token is invalid.");
            }
            if (requiresAuthorizationBody(incoming.getMethod(), path)) {
                requestBody = StreamUtils.copyToByteArray(incoming.getInputStream());
            }
            String rejection = requestAuthorization.rejection(
                    incoming.getMethod(), path, requestBody == null ? new byte[0] : requestBody, token);
            if (rejection != null) {
                return json(HttpStatus.FORBIDDEN, rejection);
            }
            String accountId = subject(token);
            if (accountId == null || internalKey.isBlank()) {
                return json(HttpStatus.UNAUTHORIZED, "Authenticated account identity could not be established.");
            }
            incoming.setAttribute("gateway.accountId", accountId);
        }

        String moduleUrl = targetFor(path);
        if (moduleUrl == null) {
            return json(HttpStatus.NOT_FOUND, "No gateway route matches this path.");
        }
        String forwardedPath = remapNotificationPath(path);
        URI target = UriComponentsBuilder.fromUriString(moduleUrl).path(forwardedPath)
                .query(incoming.getQueryString()).build(true).toUri();
        HttpHeaders headers = new HttpHeaders();
        Enumeration<String> names = incoming.getHeaderNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (!HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT))
                    && !name.equalsIgnoreCase("X-Authenticated-Account-Id")
                    && !name.equalsIgnoreCase("X-Internal-Gateway-Key")
                    && !name.equalsIgnoreCase("X-Internal-Api-Key")) {
                Collections.list(incoming.getHeaders(name)).forEach(value -> headers.add(name, value));
            }
        }
        headers.set("X-Forwarded-For", incoming.getRemoteAddr());
        Object accountId = incoming.getAttribute("gateway.accountId");
        if (accountId != null) {
            headers.set("X-Authenticated-Account-Id", accountId.toString());
            headers.set("X-Internal-Gateway-Key", internalKey);
        }
        try {
            byte[] body = requestBody == null
                    ? StreamUtils.copyToByteArray(incoming.getInputStream())
                    : requestBody;
            HttpEntity<byte[]> entity = new HttpEntity<>(body.length == 0 ? null : body, headers);
            ResponseEntity<byte[]> response = client.exchange(target, HttpMethod.valueOf(incoming.getMethod()), entity, byte[].class);
            HttpHeaders responseHeaders = new HttpHeaders();
            response.getHeaders().forEach((name, values) -> {
                if (!HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                    responseHeaders.put(name, values);
                }
            });
            return new ResponseEntity<>(response.getBody(), responseHeaders, response.getStatusCode());
        } catch (RestClientException ex) {
            return json(HttpStatus.BAD_GATEWAY, "The destination module could not be reached.");
        }
    }

    private HttpStatusCode authorize(String token) {
        if (internalKey.isBlank()) {
            return null;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Gateway-Key", internalKey);
            var response = client.postForEntity(trimTrailingSlash(identityUrl) + "/internal/auth/authorize", new HttpEntity<>(Map.of("accessToken", token), headers), byte[].class);
            return response.getStatusCode();
        } catch (RestClientException ex) {
            return null;
        }
    }

    private String targetFor(String path) {
        if (!path.startsWith("/api/")) {
            return null;
        }
        String segment = path.substring("/api/".length()).split("/", 2)[0].toLowerCase(Locale.ROOT);
        return switch (segment) {
            case "account", "authorization", "profile" ->
                identityUrl;
            case "contract", "regulation", "invoice", "receipt", "contact", "violation" ->
                contractUrl;
            case "premise", "location", "product", "businesstype", "business-type" ->
                premiseUrl;
            case "ticket", "ticketmedia", "ticket-medias", "notification", "notifications", "notificationrecipient", "notification-recipients" ->
                ticketUrl;
            case "payment" -> paymentUrl;
            default ->
                null;
        };
    }

    private static String remapNotificationPath(String path) {
        if (path.equalsIgnoreCase("/api/notifications")) {
            return "/api/Notification";
        }
        if (path.toLowerCase(Locale.ROOT).startsWith("/api/notifications/")) {
            return "/api/Notification" + path.substring("/api/notifications".length());
        }
        if (path.equalsIgnoreCase("/api/notification-recipients")) {
            return "/api/NotificationRecipient";
        }
        if (path.toLowerCase(Locale.ROOT).startsWith("/api/notification-recipients/")) {
            return "/api/NotificationRecipient" + path.substring("/api/notification-recipients".length());
        }
        return path;
    }

    static boolean isPublic(String method, String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        if (normalized.equals("/api/account/login") || normalized.equals("/api/account/login/google")
                || normalized.equals("/api/account/register") || normalized.equals("/api/account/session-instance")) {
            return true;
        }
        if (method.equalsIgnoreCase("POST") && normalized.equals("/api/contact/consultation")) {
            return true;
        }
        if (method.equalsIgnoreCase("GET") && (normalized.equals("/api/payment/ipn")
                || normalized.equals("/api/payment/return")
                || normalized.equals("/api/invoice/payment-result"))) {
            return true;
        }
        return method.equalsIgnoreCase("GET") && (normalized.equals("/api/contact")
                || hasPathPrefix(normalized, "/api/premise") || hasPathPrefix(normalized, "/api/location"));
    }

    private static boolean requiresAuthorizationBody(String method, String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        return (method.equalsIgnoreCase("POST")
                    && (normalized.equals("/api/ticket")
                        || normalized.equals("/api/ticket/batch")
                        || normalized.equals("/api/ticket/customer-contract-end-request")
                        || normalized.matches("/api/contract/[0-9a-f-]+/customer-pending-action")))
                || (method.equalsIgnoreCase("PUT") && normalized.equals("/api/ticket"));
    }

    private static boolean hasPathPrefix(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private static String trimTrailingSlash(String value) {
        return value.replaceAll("/+$", "");
    }

    private static String bearer(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7).trim();
    }

    private String subject(String token) {
        try {
            String[] parts = token.split("\\.");
            JsonNode payload = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            String subject = payload.hasNonNull("sub") ? payload.get("sub").asText() : null;
            if (subject == null) {
                return null;
            }
            UUID.fromString(subject);
            return subject;
        } catch (Exception ex) {
            return null;
        }
    }

    private ResponseEntity<byte[]> json(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapper.writeValueAsBytes(Map.of("error", message)));
    }
}
