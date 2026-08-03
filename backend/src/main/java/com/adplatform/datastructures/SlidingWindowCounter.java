package com.adplatform.datastructures;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fixed-bucket sliding window counter (coarser/cheaper than the log-based
 * rate limiter above). Used by the Budget Engine to track impression
 * *velocity* per campaign so sudden spend spikes can be detected and
 * throttled before the budget is fully drained.
 */
public class SlidingWindowCounter {

    private final long bucketSizeMillis;
    private final int bucketCount;
    private final ConcurrentHashMap<Long, AtomicLong> buckets = new ConcurrentHashMap<>();

    public SlidingWindowCounter(long bucketSizeMillis, int bucketCount) {
        this.bucketSizeMillis = bucketSizeMillis;
        this.bucketCount = bucketCount;
    }

    private long bucketKey(long timestamp) {
        return timestamp / bucketSizeMillis;
    }

    public void increment(long amount) {
        long key = bucketKey(System.currentTimeMillis());
        buckets.computeIfAbsent(key, k -> new AtomicLong()).addAndGet(amount);
        evictOld();
    }

    public long total() {
        evictOld();
        return buckets.values().stream().mapToLong(AtomicLong::get).sum();
    }

    private void evictOld() {
        long currentKey = bucketKey(System.currentTimeMillis());
        buckets.keySet().removeIf(k -> currentKey - k >= bucketCount);
    }
}
