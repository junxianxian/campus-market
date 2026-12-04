package com.example.market;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginAttemptService {

    private static final int MAX_FAILURES = 5;
    private static final long LOCK_MILLIS = 15 * 60 * 1000L;
    private static final long RECORD_TTL_MILLIS = 60 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public boolean isLocked(String phone) {
        Attempt a = attempts.get(phone);
        return a != null && a.lockedUntil() > System.currentTimeMillis();
    }

    public void recordFailure(String phone) {
        attempts.compute(phone, (k, old) -> {
            int count = (old == null ? 0 : old.failCount()) + 1;
            long lockedUntil = count >= MAX_FAILURES
                    ? System.currentTimeMillis() + LOCK_MILLIS
                    : 0L;
            return new Attempt(count, lockedUntil, System.currentTimeMillis());
        });
    }

    public void recordSuccess(String phone) {
        attempts.remove(phone);
    }

    @Scheduled(fixedRate = 10 * 60 * 1000)
    public void purgeStale() {
        long now = System.currentTimeMillis();
        attempts.entrySet().removeIf(e -> now - e.getValue().lastSeenAt() > RECORD_TTL_MILLIS);
    }

    private record Attempt(int failCount, long lockedUntil, long lastSeenAt) {}
}