package com.upms.gateway.filter;

import com.upms.gateway.security.BlacklistChecker;
import com.upms.gateway.security.JwtVerifier;
import com.upms.gateway.security.TokenClaims;
import com.upms.gateway.support.GatewayResponses;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一入口认证：OPTIONS 与白名单直接放行；其余请求校验 Bearer access token，
 * 验签通过后查黑名单，失败按统一 JSON 返回 401/500。
 */
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String ID_USER_ID = "X-User-Id";
    private static final String ID_USERNAME = "X-Username";
    private static final String ID_USER_PERMS = "X-User-Perms";

    private final JwtVerifier jwtVerifier;
    private final BlacklistChecker blacklistChecker;
    private final Set<String> whitelist;

    public AuthGlobalFilter(JwtVerifier jwtVerifier,
                            BlacklistChecker blacklistChecker,
                            @Value("${upms.auth.whitelist:/auth/login,/auth/refresh,/actuator/health}") String whitelist) {
        this.jwtVerifier = jwtVerifier;
        this.blacklistChecker = blacklistChecker;
        this.whitelist = Arrays.stream(whitelist.split(","))
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange cleanedExchange = exchange.mutate()
                .request(stripIdentityHeaders(exchange.getRequest()))
                .build();
        ServerHttpRequest request = cleanedExchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(cleanedExchange);
        }
        if (isWhitelisted(path)) {
            return chain.filter(cleanedExchange);
        }

        String token = bearerToken(request);
        if (token == null) {
            return GatewayResponses.unauthorizedOrRedirectToLogin(cleanedExchange);
        }

        TokenClaims claims;
        try {
            claims = jwtVerifier.verifyAccess(token);
        } catch (JwtException | IllegalArgumentException ex) {
            return GatewayResponses.unauthorizedOrRedirectToLogin(cleanedExchange);
        }

        return blacklistChecker.isBlacklisted(claims.jti())
                .flatMap(blacklisted -> Boolean.TRUE.equals(blacklisted)
                        ? GatewayResponses.unauthorizedOrRedirectToLogin(cleanedExchange)
                        : chain.filter(cleanedExchange))
                .onErrorResume(ex -> GatewayResponses.internalError(cleanedExchange));
    }

    @Override
    public int getOrder() {
        return -200;
    }

    private boolean isWhitelisted(String path) {
        if (whitelist.contains(path)) {
            return true;
        }
        // /api/** 会被 StripPrefix=1，白名单按外部路径与后端内部路径都能匹配。
        return path.startsWith("/api/") && whitelist.contains(path.substring(4));
    }

    private String bearerToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = header.substring(7);
        if (token.isBlank() || token.indexOf(' ') >= 0 || token.indexOf('\t') >= 0) {
            return null;
        }
        return token;
    }

    private ServerHttpRequest stripIdentityHeaders(ServerHttpRequest request) {
        return request.mutate()
                .headers(headers -> {
                    headers.remove(ID_USER_ID);
                    headers.remove(ID_USERNAME);
                    headers.remove(ID_USER_PERMS);
                })
                .build();
    }
}
