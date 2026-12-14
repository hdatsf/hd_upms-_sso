package com.upms.gateway.security;

import java.time.Instant;

/**
 * 网关只解析 access token 的只读 claim，不查库、不加载权限。
 */
public record TokenClaims(long userId, String username, String jti, String sid, Instant expiresAt) {
}
