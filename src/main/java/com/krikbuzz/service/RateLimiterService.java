package com.krikbuzz.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class RateLimiterService {

    private static final int MAX_MESSAGES = 5;
    private static final long WINDOW_MS = 10_000L;

    private final Map<Long, Deque<Long>> userTimestamps = new ConcurrentHashMap<>();

    public boolean allow(Long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> deque = userTimestamps.computeIfAbsent(userId, k -> new ArrayDeque<>());

        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MS) {
                deque.pollFirst();
            }
            if (deque.size() >= MAX_MESSAGES) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }
}