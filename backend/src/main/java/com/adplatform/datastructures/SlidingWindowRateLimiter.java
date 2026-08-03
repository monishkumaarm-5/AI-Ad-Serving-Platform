package com.adplatform.datastructures;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window-log rate limiter. Tracks request timestamps per key (e.g. IP
 * or campaignId) in a deque; a request is allowed only if fewer than
 * `maxRequests` timestamps remain inside the trailing `windowMillis` window.
 * Used to protect /serve-ad and /click from abuse/bot flooding.
 */
public class SlidingWindowRateLimiter {

    private final int maxRequests;
    private final long windowMillis;
    private final Map<String, Deque<Long>> log = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(int maxRequests, long windowMillis) {
        this.maxRequests = maxRequests;
        this.windowMillis = windowMillis;
    }

    public synchronized boolean allow(String key) {
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = log.computeIfAbsent(key, k -> new ArrayDeque<>());

        while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowMillis) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= maxRequests) {
            return false;
        }

        timestamps.addLast(now);
        return true;
    }

    public synchronized int currentCount(String key) {
        Deque<Long> timestamps = log.get(key);
        return timestamps == null ? 0 : timestamps.size();
    }
}
