package com.example.gateway.proxy;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class GatewayRateLimitFilter extends OncePerRequestFilter {

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int permitLimit;
    private final long windowNanos;

    public GatewayRateLimitFilter(@Value("${gateway.rate-limit.permit-limit:10}") int permitLimit,
            @Value("${gateway.rate-limit.window-seconds:60}") int windowSeconds) {
        this.permitLimit = Math.max(1, permitLimit);
        this.windowNanos = Duration.ofSeconds(Math.max(1, windowSeconds)).toNanos();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        String path = request.getRequestURI();
        String group = group(path);
        String client = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String key = client + ":" + group;
        long now = System.nanoTime();
        Window current = windows.compute(key, (ignored, window) -> window == null || now - window.startedAt >= windowNanos ? new Window(now, 1) : new Window(window.startedAt, window.count + 1));
        if (current.count > permitLimit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Too many requests\",\"status\":429,\"detail\":\"Rate limit exceeded. Try again after the configured window resets.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String group(String path) {
        String[] segments = path.split("/");
        if (segments.length < 3) {
            return "other-api";
        }
        return switch (segments[2].toLowerCase()) {
            case "account", "authorization", "profile" ->
                "identity";
            case "contract", "regulation", "invoice", "receipt", "contact", "violation" ->
                "contract";
            case "premise", "location", "product", "businesstype", "business-type" ->
                "premise";
            case "ticket", "ticketmedia", "ticket-medias", "notification", "notifications", "notificationrecipient", "notification-recipients" ->
                "ticket-notification";
            default ->
                "other-api";
        };
    }

    private record Window(long startedAt, int count) {}
}
