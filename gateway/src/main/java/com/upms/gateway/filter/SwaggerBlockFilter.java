package com.upms.gateway.filter;

import com.upms.gateway.support.GatewayResponses;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

/**
 * Swagger 只允许直连后端。带 /api 前缀的变体必须在 StripPrefix 之前阻断，
 * 否则 /api/swagger-ui.html 会被转发成后端的 /swagger-ui.html。
 */
@Component
public class SwaggerBlockFilter implements GlobalFilter, Ordered {

    private static final Set<String> EXACT_PATHS = Set.of(
            "/swagger-ui.html",
            "/v3/api-docs",
            "/api/swagger-ui.html",
            "/api/v3/api-docs"
    );

    private static final List<String> PREFIX_PATHS = List.of(
            "/swagger-ui/",
            "/v3/api-docs/",
            "/webjars/",
            "/api/swagger-ui/",
            "/api/v3/api-docs/",
            "/api/webjars/"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (isBlocked(path)) {
            return GatewayResponses.notFound(exchange);
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -300;
    }

    private boolean isBlocked(String path) {
        if (EXACT_PATHS.contains(path)) {
            return true;
        }
        return PREFIX_PATHS.stream().anyMatch(path::startsWith);
    }
}
