package com.upms.backend.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * JJWT 0.12.6 双 Token。access 与 refresh 通过 typ claim 区分，
 * access 的 sid 指向本次登录 refresh 的 jti，用于登出定位当前端。
 */
@Service
public class JwtService {

    public static final String ISSUER = "upms";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final SecretKey secretKey;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtService(@Value("${upms.jwt.secret}") String secret,
                      @Value("${upms.jwt.access-ttl-seconds:1800}") long accessTtlSeconds,
                      @Value("${upms.jwt.refresh-ttl-seconds:86400}") long refreshTtlSeconds) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("upms.jwt.secret 必须至少 32 字节");
        }
        this.secretKey = Keys.hmacShaKeyFor(bytes);
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    @PostConstruct
    void validateTtl() {
        if (accessTtlSeconds <= 0 || refreshTtlSeconds <= 0) {
            throw new IllegalStateException("Token TTL 必须大于 0");
        }
    }

    public long accessTtlSeconds() {
        return accessTtlSeconds;
    }

    public long refreshTtlSeconds() {
        return refreshTtlSeconds;
    }

    public String signAccess(Long userId, String username, String jti, String sid) {
        return sign(userId, username, jti, sid, TYPE_ACCESS, accessTtlSeconds);
    }

    public String signRefresh(Long userId, String username, String jti) {
        return sign(userId, username, jti, jti, TYPE_REFRESH, refreshTtlSeconds);
    }

    private String sign(Long userId, String username, String jti, String sid, String type, long ttlSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .id(jti)
                .claim("username", username)
                .claim("sid", sid)
                .claim("typ", type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public TokenClaims parseAccess(String token) {
        return parse(token, TYPE_ACCESS);
    }

    public TokenClaims parseRefresh(String token) {
        return parse(token, TYPE_REFRESH);
    }

    private TokenClaims parse(String token, String expectedType) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String type = claims.get("typ", String.class);
        if (!expectedType.equals(type)) {
            throw new IllegalArgumentException("token 类型错误");
        }
        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("token 缺少 subject");
        }
        Long userId;
        try {
            userId = Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("token subject 非法", ex);
        }
        String jti = claims.getId();
        String sid = claims.get("sid", String.class);
        if (jti == null || jti.isBlank() || sid == null || sid.isBlank()) {
            throw new IllegalArgumentException("token 缺少 jti/sid");
        }
        long exp = claims.getExpiration() == null ? 0L : claims.getExpiration().toInstant().getEpochSecond();
        return new TokenClaims(userId, claims.get("username", String.class), jti, sid, exp);
    }

    public record TokenClaims(Long userId, String username, String jti, String sid, long expEpochSecond) {
    }
}
