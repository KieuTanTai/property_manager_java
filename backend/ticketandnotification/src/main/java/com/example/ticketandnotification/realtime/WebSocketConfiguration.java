package com.example.ticketandnotification.realtime;

import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import java.util.Arrays;

@Configuration
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {
    private final NotificationWebSocketHandler handler;
    private final NotificationWebSocketHandshakeInterceptor interceptor;
    private final String[] allowedOrigins;

    public WebSocketConfiguration(NotificationWebSocketHandler handler,
            NotificationWebSocketHandshakeInterceptor interceptor,
            @Value("${ticket-notification.cors.allowed-origins:http://localhost:8443,https://localhost:8443}")
            String origins) {
        this.handler = handler;
        this.interceptor = interceptor;
        this.allowedOrigins = Arrays.stream(origins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toArray(String[]::new);
    }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/hubs/notifications").addInterceptors(interceptor).setAllowedOrigins(allowedOrigins);
    }
}
