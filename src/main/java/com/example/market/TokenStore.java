package com.example.market;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
public class TokenStore {

    private static final Duration TTL = Duration.ofHours(2);
    private static final String KEY_PREFIX = "token:";

    private final StringRedisTemplate redis;

    public TokenStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String issue(Integer userId) {
        String token = UUID.randomUUID().toString();
        redis.opsForValue().set(KEY_PREFIX + token, String.valueOf(userId), TTL);
        return token;
    }

    public Integer userIdOf(String token) {
        String value = redis.opsForValue().get(KEY_PREFIX + token);
        return value == null ? null : Integer.valueOf(value);
    }
}