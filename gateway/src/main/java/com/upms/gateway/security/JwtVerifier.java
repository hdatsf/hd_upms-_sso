package com.upms.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * 校验后端签发的 access token：HS256、iss=upms、typ=access、未过期、jti 非空。
 * 密钥不足 32 字节时在启动阶段失败，避免运行期静默使用弱密钥。
 */
@Component
public class JwtVerifier {

    public static final String TYPE_ACCESS = "access";

    private final JwtParser parser;

    public JwtVerifier(@Value("${upms.jwt.secret}") String secret,
                       @Value("${upms.jwt.issuer:upms}") String issuer,
                       @Value("${upms.jwt.clock-skew-seconds:0}") long clockSkewSeconds) {
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("upms.jwt.secret 必须至少 32 字节");
        }
        SecretKey key = Keys.hmacShaKeyFor(secretBytes);
        this.parser = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .clockSkewSeconds(Math.max(0L, clockSkewSeconds))
                .build();
    }

    public TokenClaims verifyAccess(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("token 为空");
        }
        Claims claims = parser.parseSignedClaims(token).getPayload();
        String type = claims.get("typ", String.class);
        if (!TYPE_ACCESS.equals(type)) {
            throw new JwtException("不是 access token");
        }
        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("token 缺少 subject");
        }
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("token subject 非法", ex);
        }
        String jti = claims.getId();
        if (jti == null || jti.isBlank()) {
            throw new IllegalArgumentException("token 缺少 jti");
        }
        String sid = claims.get("sid", String.class);
        if (sid == null || sid.isBlank()) {
            throw new IllegalArgumentException("token 缺少 sid");
        }
        if (claims.getExpiration() == null) {
            throw new IllegalArgumentException("token 缺少 exp");
        }
        return new TokenClaims(userId, claims.get("username", String.class), jti, sid,
                claims.getExpiration().toInstant());
    }
}
