package com.upms.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * 与后端 RedisTokenStore 共用 login:blacklist:{jti} key。
 */
@Component
@ConditionalOnProperty(name = "upms.blacklist.store", havingValue = "redis", matchIfMissing = true)
public class RedisBlacklistChecker implements BlacklistChecker {

    private final ReactiveStringRedisTemplate redisTemplate;
    private final String keyPrefix;

    public RedisBlacklistChecker(ReactiveStringRedisTemplate redisTemplate,
                                 @Value("${upms.blacklist.key-prefix:login:blacklist:}") String keyPrefix) {
        this.redisTemplate = redisTemplate;
        this.keyPrefix = keyPrefix;
    }

    @Override
    public Mono<Boolean> isBlacklisted(String jti) {
        return redisTemplate.hasKey(keyPrefix + jti).defaultIfEmpty(false);
    }
}
