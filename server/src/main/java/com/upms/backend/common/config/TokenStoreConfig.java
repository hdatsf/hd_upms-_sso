package com.upms.backend.common.config;

import com.upms.backend.auth.service.InMemoryTokenStore;
import com.upms.backend.auth.service.RedisTokenStore;
import com.upms.backend.auth.service.TokenStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class TokenStoreConfig {

    @Bean
    @ConditionalOnProperty(name = "upms.token-store", havingValue = "redis", matchIfMissing = true)
    public TokenStore redisTokenStore(StringRedisTemplate redisTemplate) {
        return new RedisTokenStore(redisTemplate);
    }

    @Bean
    @ConditionalOnProperty(name = "upms.token-store", havingValue = "memory")
    public TokenStore inMemoryTokenStore() {
        return new InMemoryTokenStore();
    }
}
