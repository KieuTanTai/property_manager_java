package com.example.gateway.application.service;

import java.util.Base64;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class GatewayRequestAuthorization {

    private final ObjectMapper mapper;

    public GatewayRequestAuthorization(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public String rejection(String method, String path, byte[] body, String accessToken) {
        Claims claims = readClaims(accessToken);
        String normalizedPath = path.toLowerCase(Locale.ROOT);

        if (HttpMethod.POST.matches(method) && isCustomerPendingContractAction(normalizedPath)) {
            String action = readTextField(body, "action");
            String permission = "Sign".equalsIgnoreCase(action) ? "CONTRACT_SIGN"
                    : "Cancel".equalsIgnoreCase(action) ? "CONTRACT_CANCEL" : null;
            if (permission == null) return "Action must be Sign or Cancel.";
            if (!claims.hasRole("CUSTOMER") || !claims.hasPermission("CONTRACT_READ_OWN")
                    || !claims.hasPermission(permission)) {
                return "Customer role with " + permission + " permission is required.";
            }
        }

        if (HttpMethod.POST.matches(method)
                && normalizedPath.equals("/api/ticket/customer-contract-end-request")
                && (!claims.hasRole("CUSTOMER") || !claims.hasPermission("CONTRACT_READ_OWN"))) {
            return "Customer contract access is required to request cancellation or termination.";
        }

        if (HttpMethod.PUT.matches(method) && normalizedPath.equals("/api/ticket")
                && requestContainsCustomerContractRequest(body)
                && !claims.hasPermission("TICKET_REQUEST_HANDLE")) {
            return "TICKET_REQUEST_HANDLE permission is required to process this request.";
        }

        if (isTicketCreation(method, normalizedPath)) {
            if (claims.roles().isEmpty()) {
                return "An assigned role is required to create tickets.";
            }
            if (requestContainsViolationTicket(body) && !claims.hasPermission("TICKET_VIOLATION_CREATE")) {
                return "TICKET_VIOLATION_CREATE permission is required.";
            }
        }

        if (isRegulationPath(normalizedPath)) {
            if (claims.roles().isEmpty()) {
                return "An assigned role is required to access regulations.";
            }
            if (!HttpMethod.GET.matches(method)) {
                boolean permissionBased = claims.hasPermission("CONTRACT_REGULATION_CREATE")
                        || claims.hasPermission("CONTRACT_REGULATION_UPDATE");
                boolean managementRole = claims.hasRole("MANAGER") || claims.hasRole("ADMIN");
                boolean authorized = permissionBased
                        ? HttpMethod.POST.matches(method)
                                ? claims.hasPermission("CONTRACT_REGULATION_CREATE")
                                : HttpMethod.PUT.matches(method)
                                        ? claims.hasPermission("CONTRACT_REGULATION_UPDATE")
                                        : HttpMethod.DELETE.matches(method)
                                                && claims.hasPermission("CONTRACT_REGULATION_REVOKE")
                        : managementRole;
                if (!authorized) {
                    return "The account is not allowed to manage regulations.";
                }
            }
        }

        if (isBusinessCatalogMutation(method, normalizedPath)) {
            String requiredPermission = getBusinessCatalogPermission(method, normalizedPath);
            boolean managementRole = claims.hasRole("MANAGER") || claims.hasRole("ADMIN");
            if (!managementRole || requiredPermission == null || !claims.hasPermission(requiredPermission)) {
                return "The account is not allowed to manage business types and products.";
            }
        }

        if (isPremiseManagementMutation(method, normalizedPath)) {
            String requiredPermission = getPremiseManagementPermission(method, normalizedPath);
            boolean hasActionPermission = requiredPermission != null
                    && claims.hasPermission(requiredPermission);
            boolean hasAnyPremiseWritePermission = claims.permissions().stream()
                    .anyMatch(GatewayRequestAuthorization::isPremiseWritePermission);
            boolean managementRole = claims.hasRole("MANAGER") || claims.hasRole("ADMIN");
            if (hasAnyPremiseWritePermission ? !hasActionPermission : !managementRole) {
                return "The account is not allowed to manage premises or locations.";
            }
        }
        return null;
    }

    private boolean requestContainsViolationTicket(byte[] body) {
        try {
            JsonNode root = mapper.readTree(body);
            if (root == null) return false;
            if (root.isArray()) {
                for (JsonNode item : root) {
                    if (isViolationTicket(item)) return true;
                }
                return false;
            }
            return isViolationTicket(root);
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean requestContainsCustomerContractRequest(byte[] body) {
        try {
            JsonNode root = mapper.readTree(body);
            if (root == null || !root.path("content").isTextual()) return false;
            String content = root.path("content").asText();
            int separator = content.indexOf(" - ");
            return separator > 0 && isUuid(content.substring(0, separator));
        } catch (Exception ignored) {
            return false;
        }
    }

    private String readTextField(byte[] body, String field) {
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode value = root == null ? null : root.get(field);
            return value != null && value.isTextual() ? value.asText() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isCustomerPendingContractAction(String path) {
        String[] segments = path.split("/");
        return segments.length == 5 && "api".equals(segments[1]) && "contract".equals(segments[2])
                && isUuid(segments[3]) && "customer-pending-action".equals(segments[4]);
    }

    private static boolean isUuid(String value) {
        try {
            java.util.UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static boolean isViolationTicket(JsonNode ticket) {
        JsonNode type = ticket.get("type");
        if (type == null || type.isNull()) return false;
        if (type.isString()) return "violation".equalsIgnoreCase(type.asText());
        return type.isNumber() && type.asInt(Integer.MIN_VALUE) == 2;
    }

    private static boolean isTicketCreation(String method, String path) {
        return HttpMethod.POST.matches(method)
                && (path.equals("/api/ticket") || path.equals("/api/ticket/batch"));
    }

    private static boolean isRegulationPath(String path) {
        return hasPathPrefix(path, "/api/regulation");
    }

    private static boolean isBusinessCatalogMutation(String method, String path) {
        if (isReadOrOptions(method)) return false;
        return hasPathPrefix(path, "/api/businesstype")
                || hasPathPrefix(path, "/api/business-type")
                || hasPathPrefix(path, "/api/product")
                || (hasPathPrefix(path, "/api/premise") && path.contains("/business-types"));
    }

    private static boolean isPremiseManagementMutation(String method, String path) {
        if (isReadOrOptions(method) || isBusinessCatalogMutation(method, path)) return false;
        return hasPathPrefix(path, "/api/premise") || hasPathPrefix(path, "/api/location");
    }

    private static boolean isReadOrOptions(String method) {
        return HttpMethod.GET.matches(method) || HttpMethod.HEAD.matches(method)
                || HttpMethod.OPTIONS.matches(method);
    }

    private static String getPremiseManagementPermission(String method, String path) {
        if (hasPathPrefix(path, "/api/location")) {
            if (HttpMethod.POST.matches(method)) return "PREMISE_LOCATION_CREATE";
            if (HttpMethod.PUT.matches(method)) return "PREMISE_LOCATION_UPDATE";
            if (HttpMethod.DELETE.matches(method)) return "PREMISE_LOCATION_REVOKE";
            return null;
        }
        if (path.contains("/images")) {
            return HttpMethod.DELETE.matches(method) ? "PREMISE_MEDIA_DELETE_HARD" : "PREMISE_UPDATE";
        }
        if (HttpMethod.POST.matches(method)) return "PREMISE_CREATE";
        if (HttpMethod.PUT.matches(method)) return "PREMISE_UPDATE";
        if (HttpMethod.PATCH.matches(method)) return "PREMISE_STATUS_UPDATE";
        if (HttpMethod.DELETE.matches(method)) return "PREMISE_UPDATE";
        return null;
    }

    private static String getBusinessCatalogPermission(String method, String path) {
        if (path.contains("/business-types")) {
            return HttpMethod.DELETE.matches(method) ? "PREMISE_BUSINESS_REVOKE" : "PREMISE_BUSINESS_ASSIGN";
        }
        if (hasPathPrefix(path, "/api/businesstype") || hasPathPrefix(path, "/api/business-type")) {
            return HttpMethod.PATCH.matches(method) || HttpMethod.DELETE.matches(method)
                    ? "PREMISE_BUSINESS_REVOKE" : "PREMISE_BUSINESS_CREATE";
        }
        return HttpMethod.DELETE.matches(method) ? "PREMISE_WHITELIST_REVOKE" : "PREMISE_WHITELIST_CREATE";
    }

    private static boolean isPremiseWritePermission(String permission) {
        return Set.of("PREMISE_CREATE", "PREMISE_UPDATE", "PREMISE_BUSINESS_CREATE",
                "PREMISE_BUSINESS_ASSIGN", "PREMISE_BUSINESS_REVOKE", "PREMISE_WHITELIST_CREATE",
                "PREMISE_WHITELIST_REVOKE", "PREMISE_LOCATION_CREATE", "PREMISE_LOCATION_UPDATE",
                "PREMISE_LOCATION_REVOKE", "PREMISE_STATUS_UPDATE", "PREMISE_MEDIA_DELETE_HARD")
                .contains(permission.toUpperCase(Locale.ROOT));
    }

    private static boolean hasPathPrefix(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private Claims readClaims(String accessToken) {
        try {
            String[] parts = accessToken.split("\\.");
            if (parts.length != 3) return Claims.EMPTY;
            JsonNode payload = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            return new Claims(readClaim(payload.get("roles")), readClaim(payload.get("permissions")));
        } catch (Exception ignored) {
            return Claims.EMPTY;
        }
    }

    private static Set<String> readClaim(JsonNode claim) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (claim == null || claim.isNull()) return Collections.unmodifiableSet(values);
        if (claim.isString()) {
            addClaim(values, claim.asText());
        } else if (claim.isArray()) {
            for (JsonNode item : claim) {
                if (item.isString()) addClaim(values, item.asText());
            }
        }
        return Collections.unmodifiableSet(values);
    }

    private static void addClaim(Set<String> values, String value) {
        if (value != null && !value.isBlank()) values.add(value);
    }

    private record Claims(Set<String> roles, Set<String> permissions) {
        private static final Claims EMPTY = new Claims(Set.of(), Set.of());

        private boolean hasRole(String expected) {
            return roles.contains(expected);
        }

        private boolean hasPermission(String expected) {
            return permissions.contains(expected);
        }
    }
}
