package com.platform.common.security;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding windows. Enough for a single JVM. Production with several instances
 * should put the same limits on the reverse proxy or Redis.
 */
@Component
public class RateLimitService {

    private static final int MAX_KEYS = 20_000;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key, int maxHits, long windowMs) {
        if (windows.size() > MAX_KEYS) {
            int evicted = 0;
            for (var iterator = windows.keySet().iterator(); iterator.hasNext() && evicted < 2_000; ) {
                iterator.next();
                iterator.remove();
                evicted++;
            }
        }
        Window window = windows.computeIfAbsent(key, ignored -> new Window());
        return window.tryAcquire(maxHits, windowMs);
    }

    private static final class Window {
        private final Deque<Long> hits = new ArrayDeque<>();

        synchronized boolean tryAcquire(int maxHits, long windowMs) {
            long now = System.currentTimeMillis();
            long cutoff = now - windowMs;
            Iterator<Long> iterator = hits.iterator();
            while (iterator.hasNext()) {
                if (iterator.next() >= cutoff) {
                    break;
                }
                iterator.remove();
            }
            if (hits.size() >= maxHits) {
                return false;
            }
            hits.addLast(now);
            return true;
        }
    }
}
