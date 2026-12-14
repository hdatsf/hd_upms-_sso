package com.upms.gateway.security;

import io.jsonwebtoken.Jwts;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * 测试用 token 构造器；仅 test scope 使用。
 */
public final class AuthTestTokens {

    private AuthTestTokens() {
    }

    public static String access(String secret, String jti) {
        return Jwts.builder()
                .issuer("upms")
                .subject("1")
                .id(jti)
                .claim("username", "admin")
                .claim("sid", "sid-1")
                .claim("typ", "access")
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)),
                        Jwts.SIG.HS256)
                .compact();
    }
}
