package com.example.market;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;

@Component
public class TokenStore {

    private static final long TTL_MILLIS = 2 * 60 * 60 * 1000L;

    private final Map<String, TokenInfo> tokens = new ConcurrentHashMap<>();

    public String issue(Integer userId) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, new TokenInfo(userId, System.currentTimeMillis() + TTL_MILLIS));
        return token;
    }

    public Integer userIdOf(String token) {
        TokenInfo info = tokens.get(token);
        if (info == null) {
            return null;
        }
        if (info.expiresAt() < System.currentTimeMillis()) {
            tokens.remove(token);
            return null;
        }
        return info.userId();
    }

    @Scheduled(fixedRate = 10 * 60 * 1000)
    public void purgeExpired() {
        long now = System.currentTimeMillis();
        tokens.entrySet().removeIf(e -> e.getValue().expiresAt() < now);
    }

    private record TokenInfo(Integer userId, long expiresAt) {}
}