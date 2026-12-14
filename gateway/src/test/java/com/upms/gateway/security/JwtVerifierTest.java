package com.upms.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtVerifierTest {

    private static final String SECRET = "upms-gateway-test-secret-32-bytes-min!";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    private final JwtVerifier verifier = new JwtVerifier(SECRET, "upms", 0);

    @Test
    void acceptsValidAccessToken() {
        String token = token("access", "upms", Instant.now().plusSeconds(300), "jti-1", "sid-1");

        TokenClaims claims = verifier.verifyAccess(token);

        assertThat(claims.userId()).isEqualTo(1L);
        assertThat(claims.username()).isEqualTo("admin");
        assertThat(claims.jti()).isEqualTo("jti-1");
        assertThat(claims.sid()).isEqualTo("sid-1");
    }

    @Test
    void rejectsExpiredToken() {
        String token = token("access", "upms", Instant.now().minusSeconds(60), "jti-1", "sid-1");

        assertThatThrownBy(() -> verifier.verifyAccess(token)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsTamperedSignature() {
        String token = token("access", "upms", Instant.now().plusSeconds(300), "jti-1", "sid-1");
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

        assertThatThrownBy(() -> verifier.verifyAccess(tampered)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsRefreshToken() {
        String token = token("refresh", "upms", Instant.now().plusSeconds(300), "jti-1", "jti-1");

        assertThatThrownBy(() -> verifier.verifyAccess(token)).hasMessageContaining("access token");
    }

    @Test
    void rejectsWrongIssuer() {
        String token = token("access", "other", Instant.now().plusSeconds(300), "jti-1", "sid-1");

        assertThatThrownBy(() -> verifier.verifyAccess(token)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsMissingJti() {
        String token = Jwts.builder()
                .issuer("upms")
                .subject("1")
                .claim("username", "admin")
                .claim("sid", "sid-1")
                .claim("typ", "access")
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(KEY, Jwts.SIG.HS256)
                .compact();

        assertThatThrownBy(() -> verifier.verifyAccess(token)).hasMessageContaining("jti");
    }

    @Test
    void failsFastOnShortSecret() {
        assertThatThrownBy(() -> new JwtVerifier("too-short", "upms", 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    private String token(String type, String issuer, Instant expiresAt, String jti, String sid) {
        return Jwts.builder()
                .issuer(issuer)
                .subject("1")
                .id(jti)
                .claim("username", "admin")
                .claim("sid", sid)
                .claim("typ", type)
                .issuedAt(new Date())
                .expiration(Date.from(expiresAt))
                .signWith(KEY, Jwts.SIG.HS256)
                .compact();
    }
}
