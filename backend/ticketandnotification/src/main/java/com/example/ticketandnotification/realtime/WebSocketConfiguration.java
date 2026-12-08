package com.example.ticketandnotification.realtime;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {
    private final NotificationWebSocketHandler handler;
    private final NotificationWebSocketHandshakeInterceptor interceptor;
    public WebSocketConfiguration(NotificationWebSocketHandler handler, NotificationWebSocketHandshakeInterceptor interceptor) {
        this.handler = handler;
        this.interceptor = interceptor;
    }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/hubs/notifications").addInterceptors(interceptor).setAllowedOriginPatterns("*");
    }
}
