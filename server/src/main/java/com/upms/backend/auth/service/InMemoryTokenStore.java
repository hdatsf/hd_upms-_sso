package com.upms.backend.auth.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 测试/H2 profile 使用的内存 TokenStore，支持 TTL 过期。
 */
public class InMemoryTokenStore implements TokenStore {

    private record Entry(String value, Instant expireAt) {
        boolean expired() {
            return Instant.now().isAfter(expireAt);
        }
    }

    private final Map<String, Entry> refreshTokens = new ConcurrentHashMap<>();
    private final Map<String, Instant> blacklist = new ConcurrentHashMap<>();

    @Override
    public void saveRefresh(Long userId, String jti, String token, long ttlSeconds) {
        refreshTokens.put(refreshKey(userId, jti), new Entry(token, Instant.now().plusSeconds(ttlSeconds)));
    }

    @Override
    public String getRefresh(Long userId, String jti) {
        Entry entry = refreshTokens.get(refreshKey(userId, jti));
        if (entry == null) {
            return null;
        }
        if (entry.expired()) {
            refreshTokens.remove(refreshKey(userId, jti));
            return null;
        }
        return entry.value();
    }

    @Override
    public void deleteRefresh(Long userId, String jti) {
        refreshTokens.remove(refreshKey(userId, jti));
    }

    @Override
    public void deleteAllRefresh(Long userId) {
        String prefix = userId + ":";
        refreshTokens.keySet().removeIf(key -> key.startsWith(prefix));
    }

    @Override
    public void blacklist(String jti, long ttlSeconds) {
        if (ttlSeconds > 0) {
            blacklist.put(jti, Instant.now().plusSeconds(ttlSeconds));
        }
    }

    @Override
    public boolean isBlacklisted(String jti) {
        Instant expireAt = blacklist.get(jti);
        if (expireAt == null) {
            return false;
        }
        if (Instant.now().isAfter(expireAt)) {
            blacklist.remove(jti);
            return false;
        }
        return true;
    }

    private String refreshKey(Long userId, String jti) {
        return userId + ":" + jti;
    }
}
