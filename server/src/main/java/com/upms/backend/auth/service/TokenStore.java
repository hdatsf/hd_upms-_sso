package com.upms.backend.auth.service;

/**
 * refreshToken 与 access 黑名单存储。生产 Redis，测试内存。
 */
public interface TokenStore {

    void saveRefresh(Long userId, String jti, String token, long ttlSeconds);

    String getRefresh(Long userId, String jti);

    void deleteRefresh(Long userId, String jti);

    /** 删除某用户所有端的 refreshToken（重置密码等场景强制下线）。 */
    void deleteAllRefresh(Long userId);

    void blacklist(String jti, long ttlSeconds);

    boolean isBlacklisted(String jti);
}
