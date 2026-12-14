package com.upms.gateway.web;

import com.upms.gateway.support.GatewayResponses;
import org.springframework.core.Ordered;
import org.springframework.core.io.Resource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * 网关统一托管前端：外部用户只访问网关一个地址（默认 {@code http://localhost:7000}）。
 *
 * <p>GET 的页面请求与静态资源直接由网关返回构建产物；未命中的无扩展名路径回退
 * {@code index.html}，交给前端路由守卫判断登录态并跳转 {@code /login}。
 * {@code /api/**}、{@code /auth/**}、Actuator 与 Swagger 路径保持原有网关行为。</p>
 */
@Component
public class SpaWebFilter implements WebFilter, Ordered {

    private static final List<String> RESERVED_PREFIXES = List.of(
            "/api/",
            "/auth/",
            "/actuator",
            "/swagger-ui",
            "/v3/api-docs",
            "/webjars"
    );

    private static final List<String> RESERVED_EXACT = List.of("/api", "/auth");

    private static final String MISSING_BUILD_MESSAGE =
            "前端构建产物未找到，请先在 web/ 下执行 npm run build。";

    private final SpaResourceResolver resolver;
    private final SpaWebProperties properties;
    private final String index;

    public SpaWebFilter(SpaResourceResolver resolver, SpaWebProperties properties) {
        this.resolver = resolver;
        this.properties = properties;
        this.index = properties.getIndex() == null ? "index.html" : properties.getIndex();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!properties.isEnabled()) {
            return chain.filter(exchange);
        }
        ServerHttpRequest request = exchange.getRequest();
        if (!HttpMethod.GET.equals(request.getMethod())) {
            return chain.filter(exchange);
        }
        String path = request.getURI().getPath();
        if (isReserved(path)) {
            return chain.filter(exchange);
        }
        String relative = SpaResourceResolver.normalize(path);
        if (relative == null) {
            return GatewayResponses.notFound(exchange);
        }
        if (relative.isEmpty()) {
            return serveIndex(exchange);
        }
        Resource resource = resolver.resolve(relative);
        if (resource != null) {
            return write(exchange, resource, relative.equals(index));
        }
        if ("favicon.ico".equals(relative)) {
            // 未提供图标时返回 204，避免浏览器控制台出现无意义的 404 资源错误。
            exchange.getResponse().setStatusCode(HttpStatus.NO_CONTENT);
            return exchange.getResponse().setComplete();
        }
        if (looksLikeAsset(relative)) {
            // 缺失的静态资源返回真实 404，避免把 index.html 当作 JS/CSS 返回。
            return GatewayResponses.notFound(exchange);
        }
        return serveIndex(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }

    private Mono<Void> serveIndex(ServerWebExchange exchange) {
        Resource entry = resolver.resolveIndex();
        if (entry == null) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
            response.getHeaders().setContentType(MediaType.TEXT_PLAIN);
            return response.writeWith(Mono.just(response.bufferFactory()
                    .wrap(MISSING_BUILD_MESSAGE.getBytes(StandardCharsets.UTF_8))));
        }
        return write(exchange, entry, true);
    }

    private Mono<Void> write(ServerWebExchange exchange, Resource resource, boolean noStore) {
        ServerHttpResponse response = exchange.getResponse();
        try {
            byte[] bytes = resource.getInputStream().readAllBytes();
            MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                    .orElse(MediaType.APPLICATION_OCTET_STREAM);
            if (response.getStatusCode() == null) {
                response.setStatusCode(HttpStatus.OK);
            }
            response.getHeaders().setContentType(mediaType);
            response.getHeaders().setContentLength(bytes.length);
            response.getHeaders().setCacheControl(noStore
                    ? CacheControl.noStore()
                    : CacheControl.maxAge(Duration.ofHours(1)).cachePublic());
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (IOException ex) {
            return GatewayResponses.internalError(exchange);
        }
    }

    private boolean isReserved(String path) {
        if (RESERVED_EXACT.contains(path)) {
            return true;
        }
        return RESERVED_PREFIXES.stream().anyMatch(path::startsWith);
    }

    private boolean looksLikeAsset(String relative) {
        int slash = relative.lastIndexOf('/');
        String name = slash >= 0 ? relative.substring(slash + 1) : relative;
        return name.indexOf('.') > 0;
    }
}
