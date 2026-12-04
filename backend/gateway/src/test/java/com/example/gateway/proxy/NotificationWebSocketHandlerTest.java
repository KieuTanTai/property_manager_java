package com.example.gateway.proxy;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.net.http.WebSocket;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.web.socket.WebSocketSession;

class NotificationWebSocketHandlerTest {

    @Test
    void queuesSignalRHandshakeUntilUpstreamWebSocketIsReady() {
        WebSocketSession client = mock(WebSocketSession.class);
        WebSocket upstream = mock(WebSocket.class);
        NotificationWebSocketHandler.RelayConnection connection =
                new NotificationWebSocketHandler.RelayConnection(client);

        connection.sendText("{\"protocol\":\"json\",\"version\":1}\u001e", true);
        connection.sendText("{\"type\":6}\u001e", true);

        verifyNoInteractions(upstream);

        connection.attach(upstream);

        InOrder inOrder = inOrder(upstream);
        inOrder.verify(upstream).sendText("{\"protocol\":\"json\",\"version\":1}\u001e", true);
        inOrder.verify(upstream).sendText("{\"type\":6}\u001e", true);
    }

    @Test
    void closesUpstreamWhenClientDisconnectsBeforeUpstreamConnects() {
        WebSocketSession client = mock(WebSocketSession.class);
        WebSocket upstream = mock(WebSocket.class);
        NotificationWebSocketHandler.RelayConnection connection =
                new NotificationWebSocketHandler.RelayConnection(client);

        connection.close(org.springframework.web.socket.CloseStatus.NORMAL);
        connection.attach(upstream);

        verify(upstream).sendClose(WebSocket.NORMAL_CLOSURE, "Client disconnected");
    }
}
