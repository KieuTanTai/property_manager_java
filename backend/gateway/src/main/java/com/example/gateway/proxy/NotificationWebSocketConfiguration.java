package com.example.gateway.proxy;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class NotificationWebSocketConfiguration implements WebSocketConfigurer {

    private final NotificationWebSocketHandler handler;
    private final NotificationHandshakeInterceptor interceptor;

    public NotificationWebSocketConfiguration(NotificationWebSocketHandler handler, NotificationHandshakeInterceptor interceptor) {
        this.handler = handler;
        this.interceptor = interceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/hubs/notifications", "/hubs/notifications/**")
                .addInterceptors(interceptor).setAllowedOriginPatterns("*");
    }
}
