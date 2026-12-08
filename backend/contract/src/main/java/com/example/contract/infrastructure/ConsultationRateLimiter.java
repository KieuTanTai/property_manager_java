package com.example.contract.infrastructure;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ConsultationRateLimiter {

    private static final long WINDOW_NANOS = 60_000_000_000L;
    private static final int PERMIT_LIMIT = 5;

    private final Map<String, Window> windows = new HashMap<>();

    public synchronized boolean allow(String clientIp) {
        long now = System.nanoTime();
        String key = clientIp == null || clientIp.isBlank() ? "unknown" : clientIp;
        Window window = windows.get(key);
        if (window == null || now - window.startedAtNanos >= WINDOW_NANOS) {
            windows.put(key, new Window(now, 1));
            removeExpiredWindows(now);
            return true;
        }
        if (window.requestCount >= PERMIT_LIMIT) {
            return false;
        }
        window.requestCount++;
        return true;
    }

    private void removeExpiredWindows(long now) {
        if (windows.size() < 1024) {
            return;
        }
        Iterator<Window> iterator = windows.values().iterator();
        while (iterator.hasNext()) {
            if (now - iterator.next().startedAtNanos >= WINDOW_NANOS) {
                iterator.remove();
            }
        }
    }

    private static final class Window {
        private final long startedAtNanos;
        private int requestCount;

        private Window(long startedAtNanos, int requestCount) {
            this.startedAtNanos = startedAtNanos;
            this.requestCount = requestCount;
        }
    }
}
