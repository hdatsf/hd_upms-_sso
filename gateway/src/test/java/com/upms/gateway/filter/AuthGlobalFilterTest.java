package com.upms.gateway.filter;

import com.upms.gateway.security.AuthTestTokens;
import com.upms.gateway.security.InMemoryBlacklistChecker;
import com.upms.gateway.security.JwtVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AuthGlobalFilterTest {

    private static final String SECRET = "upms-gateway-test-secret-32-bytes-min!";

    private final JwtVerifier verifier = new JwtVerifier(SECRET, "upms", 0);
    private final InMemoryBlacklistChecker blacklist = new InMemoryBlacklistChecker();
    private final AuthGlobalFilter filter = new AuthGlobalFilter(verifier, blacklist,
            "/auth/login,/auth/refresh,/actuator/health");

    @Test
    void rejectsMissingTokenWithUnifiedBody() {
        MockServerWebExchange exchange = get("/api/system/user/page", null);
        AtomicBoolean called = new AtomicBoolean(false);

        filter.filter(exchange, chain(called, null)).block();

        assertThat(called).isFalse();
        assertThat(body(exchange)).contains("\"code\":401")
                .contains("未登录或登录已过期")
                .contains("\"data\":null");
    }

    @Test
    void redirectsHtmlNavigationToLoginPage() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/system/user/page")
                        .header(HttpHeaders.ACCEPT, "text/html,application/xhtml+xml")
                        .build());
        AtomicBoolean called = new AtomicBoolean(false);

        filter.filter(exchange, chain(called, null)).block();

        assertThat(called).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(exchange.getResponse().getHeaders().getFirst(HttpHeaders.LOCATION))
                .isEqualTo("/login?redirect=%2F");
    }

    @Test
    void rejectsMalformedAuthorizationHeader() {
        MockServerWebExchange exchange = get("/api/system/user/page", "Token abc");

        filter.filter(exchange, chain(new AtomicBoolean(false), null)).block();

        assertThat(body(exchange)).contains("\"code\":401");
    }

    @Test
    void acceptsValidAccessToken() {
        String token = AuthTestTokens.access(SECRET, "jti-ok");
        MockServerWebExchange exchange = get("/api/system/user/page", "Bearer " + token);
        AtomicBoolean called = new AtomicBoolean(false);
        AtomicReference<ServerHttpRequest> forwarded = new AtomicReference<>();

        filter.filter(exchange, chain(called, forwarded)).block();

        assertThat(called).isTrue();
        assertThat(forwarded.get().getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer " + token);
    }

    @Test
    void whitelistsLoginRefreshAndHealth() {
        assertThat(passesWithoutToken("/api/auth/login")).isTrue();
        assertThat(passesWithoutToken("/auth/login")).isTrue();
        assertThat(passesWithoutToken("/api/auth/refresh")).isTrue();
        assertThat(passesWithoutToken("/auth/refresh")).isTrue();
        assertThat(passesWithoutToken("/actuator/health")).isTrue();
    }

    @Test
    void doesNotWhitelistTrailingSlashVariant() {
        assertThat(passesWithoutToken("/api/auth/login/")).isFalse();
        assertThat(passesWithoutToken("/auth/login/")).isFalse();
    }

    @Test
    void allowsOptionsPreflightWithoutToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.method(HttpMethod.OPTIONS, "/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .build());
        AtomicBoolean called = new AtomicBoolean(false);

        filter.filter(exchange, chain(called, null)).block();

        assertThat(called).isTrue();
    }

    @Test
    void rejectsBlacklistedToken() {
        String token = AuthTestTokens.access(SECRET, "jti-blocked");
        blacklist.blacklist("jti-blocked", Duration.ofMinutes(1));
        MockServerWebExchange exchange = get("/api/system/user/page", "Bearer " + token);

        filter.filter(exchange, chain(new AtomicBoolean(false), null)).block();

        assertThat(body(exchange)).contains("\"code\":401");
    }

    @Test
    void returns500WhenBlacklistStoreFails() {
        AuthGlobalFilter failingFilter = new AuthGlobalFilter(verifier,
                jti -> Mono.error(new IllegalStateException("redis down")),
                "/auth/login,/auth/refresh,/actuator/health");
        String token = AuthTestTokens.access(SECRET, "jti-1");
        MockServerWebExchange exchange = get("/api/system/user/page", "Bearer " + token);

        failingFilter.filter(exchange, chain(new AtomicBoolean(false), null)).block();

        assertThat(body(exchange)).contains("\"code\":500")
                .contains("系统繁忙，请稍后重试")
                .doesNotContain("redis down");
    }

    @Test
    void removesSpoofedIdentityHeaders() {
        String token = AuthTestTokens.access(SECRET, "jti-ok");
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/system/user/page")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header("X-User-Id", "999")
                        .header("X-Username", "attacker")
                        .header("X-User-Perms", "*")
                        .build());
        AtomicReference<ServerHttpRequest> forwarded = new AtomicReference<>();

        filter.filter(exchange, chain(new AtomicBoolean(false), forwarded)).block();

        HttpHeaders headers = forwarded.get().getHeaders();
        assertThat(headers.getFirst("X-User-Id")).isNull();
        assertThat(headers.getFirst("X-Username")).isNull();
        assertThat(headers.getFirst("X-User-Perms")).isNull();
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).startsWith("Bearer ");
    }

    private boolean passesWithoutToken(String path) {
        MockServerWebExchange exchange = get(path, null);
        AtomicBoolean called = new AtomicBoolean(false);
        filter.filter(exchange, chain(called, null)).block();
        return called.get();
    }

    private MockServerWebExchange get(String path, String authorization) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.get(path);
        if (authorization != null) {
            builder.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return MockServerWebExchange.from(builder.build());
    }

    private GatewayFilterChain chain(AtomicBoolean called, AtomicReference<ServerHttpRequest> forwarded) {
        return exchange -> {
            called.set(true);
            if (forwarded != null) {
                forwarded.set(exchange.getRequest());
            }
            return Mono.empty();
        };
    }

    private String body(MockServerWebExchange exchange) {
        return exchange.getResponse().getBodyAsString().block();
    }
}
