package com.example.gateway.proxy;

import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Consumer;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

final class RelayConnection {
    private final WebSocketSession client;
    private final Queue<Consumer<WebSocket>> pending = new ArrayDeque<>();
    private WebSocket upstream;
    private boolean closed;

    RelayConnection(WebSocketSession client) {
        this.client = client;
    }

    synchronized void attach(WebSocket socket) {
        if (closed) {
            socket.sendClose(WebSocket.NORMAL_CLOSURE, "Client disconnected");
            return;
        }
        upstream = socket;
        while (!pending.isEmpty()) {
            pending.remove().accept(socket);
        }
    }

    synchronized void sendText(String payload, boolean last) {
        send(socket -> socket.sendText(payload, last));
    }

    synchronized void sendBinary(byte[] payload, boolean last) {
        send(socket -> socket.sendBinary(ByteBuffer.wrap(payload), last));
    }

    private void send(Consumer<WebSocket> message) {
        if (closed) {
            return;
        }
        if (upstream == null) {
            pending.add(message);
        } else {
            message.accept(upstream);
        }
    }

    synchronized void fail() {
        closed = true;
        pending.clear();
        try {
            if (client.isOpen()) {
                client.close(CloseStatus.SERVER_ERROR);
            }
        } catch (Exception ignored) {
        }
    }

    synchronized void close(CloseStatus status) {
        if (closed) {
            return;
        }
        closed = true;
        pending.clear();
        if (upstream != null) {
            upstream.sendClose(status.getCode(), status.getReason() == null ? "" : status.getReason());
        }
    }
}
