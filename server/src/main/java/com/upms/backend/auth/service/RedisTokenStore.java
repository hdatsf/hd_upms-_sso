package com.upms.backend.auth.service;

import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.Set;

/**
 * Redis 实现：login:refresh:{userId}:{jti}、login:blacklist:{jti}。
 */
public class RedisTokenStore implements TokenStore {

    private static final String REFRESH_PREFIX = "login:refresh:";
    private static final String BLACKLIST_PREFIX = "login:blacklist:";

    private final StringRedisTemplate redisTemplate;

    public RedisTokenStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void saveRefresh(Long userId, String jti, String token, long ttlSeconds) {
        redisTemplate.opsForValue().set(refreshKey(userId, jti), token, Duration.ofSeconds(ttlSeconds));
    }

    @Override
    public String getRefresh(Long userId, String jti) {
        return redisTemplate.opsForValue().get(refreshKey(userId, jti));
    }

    @Override
    public void deleteRefresh(Long userId, String jti) {
        redisTemplate.delete(refreshKey(userId, jti));
    }

    @Override
    public void deleteAllRefresh(Long userId) {
        Set<String> keys = redisTemplate.keys(REFRESH_PREFIX + userId + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Override
    public void blacklist(String jti, long ttlSeconds) {
        if (ttlSeconds > 0) {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + jti, "1", Duration.ofSeconds(ttlSeconds));
        }
    }

    @Override
    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jti));
    }

    private String refreshKey(Long userId, String jti) {
        return REFRESH_PREFIX + userId + ":" + jti;
    }
}
