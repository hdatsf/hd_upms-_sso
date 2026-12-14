package com.upms.gateway.security;

import reactor.core.publisher.Mono;

/**
 * access token 吊销检查。Redis 实现必须 fail closed：连接异常向上抛，
 * 由过滤器统一转换为 500，而不是当作“未命中”放行。
 */
public interface BlacklistChecker {

    Mono<Boolean> isBlacklisted(String jti);
}
