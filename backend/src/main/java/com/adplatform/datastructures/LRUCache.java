package com.adplatform.datastructures;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thread-safe fixed-capacity LRU cache built on LinkedHashMap's access-order mode.
 * Used to cache the winning ad decision for a given targeting signature
 * (location+age+language+device+category) so repeat /serve-ad calls with the
 * same signature within a short window skip full re-ranking.
 */
public class LRUCache<K, V> {

    private final int capacity;
    private final LinkedHashMap<K, V> map;

    public LRUCache(int capacity) {
        this.capacity = capacity;
        // accessOrder=true -> get() moves entry to the end (most recently used)
        this.map = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > LRUCache.this.capacity;
            }
        };
    }

    public synchronized V get(K key) {
        return map.get(key);
    }

    public synchronized void put(K key, V value) {
        map.put(key, value);
    }

    public synchronized boolean contains(K key) {
        return map.containsKey(key);
    }

    public synchronized void evict(K key) {
        map.remove(key);
    }

    public synchronized int size() {
        return map.size();
    }
}
