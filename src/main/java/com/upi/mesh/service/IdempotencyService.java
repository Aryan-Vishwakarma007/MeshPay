package com.upi.mesh.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@EnableScheduling
public class IdempotencyService {

    private final Map<String, Instant> seen = new ConcurrentHashMap<>();
    private final Clock clock;

    public IdempotencyService(Clock clock) {
        this.clock = clock;
    }

    public boolean claim(String hash) {
        return seen.putIfAbsent(hash, clock.instant()) == null;   // atomic
    }

    public void release(String hash) {
        seen.remove(hash);
    }

    public void clear() {
        seen.clear();
    }

    @Scheduled(fixedDelay = 60_000)
    public void evictExpired() {
        Instant cutoff = clock.instant().minusSeconds(86_700);    // 24h + 5 min
        seen.values().removeIf(time -> time.isBefore(cutoff));
    }
}
