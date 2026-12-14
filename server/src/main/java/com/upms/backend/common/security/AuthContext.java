package com.upms.backend.common.security;

import java.util.Set;

/**
 * 当前请求的登录用户上下文，由 JwtAuthenticationFilter 写入、finally 清理。
 */
public record AuthContext(
        Long userId,
        String username,
        Long deptId,
        Set<String> permissions,
        Set<String> roles,
        String jti,
        String sid,
        long expEpochSecond) {

    public boolean hasPermission(String permission) {
        return permission != null && permissions != null && permissions.contains(permission);
    }
}
