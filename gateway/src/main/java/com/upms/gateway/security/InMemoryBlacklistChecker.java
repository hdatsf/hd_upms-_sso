package com.upms.gateway.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 仅用于 test profile / 单测的进程内黑名单，避免测试依赖 Redis。
 */
@Component
@ConditionalOnProperty(name = "upms.blacklist.store", havingValue = "memory")
public class InMemoryBlacklistChecker implements BlacklistChecker {

    private final ConcurrentHashMap<String, Instant> entries = new ConcurrentHashMap<>();

    @Override
    public Mono<Boolean> isBlacklisted(String jti) {
        Instant expiresAt = entries.get(jti);
        if (expiresAt == null) {
            return Mono.just(false);
        }
        if (!expiresAt.isAfter(Instant.now())) {
            entries.remove(jti, expiresAt);
            return Mono.just(false);
        }
        return Mono.just(true);
    }

    public void blacklist(String jti, Duration ttl) {
        if (ttl != null && !ttl.isNegative() && !ttl.isZero()) {
            entries.put(jti, Instant.now().plus(ttl));
        }
    }

    public void clear() {
        entries.clear();
    }
}
