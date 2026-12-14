package com.upms.gateway.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 网关统一写出 {code,message,data}。所有调用点先检查 isCommitted，
 * 避免过滤器链与异常处理器重复写响应。
 */
public final class GatewayResponses {

    public static final String UNAUTHORIZED_MESSAGE = "未登录或登录已过期";
    public static final String INTERNAL_ERROR_MESSAGE = "系统繁忙，请稍后重试";
    public static final String NOT_FOUND_MESSAGE = "资源不存在";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private GatewayResponses() {
    }

    public static Mono<Void> unauthorized(ServerWebExchange exchange) {
        return write(exchange, HttpStatus.OK, 401, UNAUTHORIZED_MESSAGE);
    }

    /**
     * 未认证时的统一出口：浏览器地址栏导航（Accept 含 text/html）优先 302 跳登录页，
     * API/程序调用仍返回 HTTP 200 + {code:401}，保持既有接口契约。
     */
    public static Mono<Void> unauthorizedOrRedirectToLogin(ServerWebExchange exchange) {
        if (isHtmlNavigation(exchange.getRequest())) {
            return redirectToLogin(exchange);
        }
        return unauthorized(exchange);
    }

    public static Mono<Void> redirectToLogin(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        String path = exchange.getRequest().getURI().getRawPath();
        String query = exchange.getRequest().getURI().getRawQuery();
        // API/认证地址本身不是页面，登录后回仪表盘，避免把接口地址写入 redirect。
        String target = path;
        if (path.startsWith("/api/") || path.startsWith("/auth/")) {
            target = "/";
        } else if (query != null && !query.isEmpty()) {
            target = path + "?" + query;
        }
        String location = "/login?redirect=" + URLEncoder.encode(target, StandardCharsets.UTF_8);
        response.setStatusCode(HttpStatus.FOUND);
        response.getHeaders().set(HttpHeaders.LOCATION, location);
        response.getHeaders().setCacheControl("no-store");
        return response.setComplete();
    }

    private static boolean isHtmlNavigation(ServerHttpRequest request) {
        if (!HttpMethod.GET.equals(request.getMethod())) {
            return false;
        }
        String accept = request.getHeaders().getFirst(HttpHeaders.ACCEPT);
        return accept != null && accept.contains(MediaType.TEXT_HTML_VALUE);
    }

    public static Mono<Void> internalError(ServerWebExchange exchange) {
        return write(exchange, HttpStatus.OK, 500, INTERNAL_ERROR_MESSAGE);
    }

    public static Mono<Void> notFound(ServerWebExchange exchange) {
        return write(exchange, HttpStatus.NOT_FOUND, 404, NOT_FOUND_MESSAGE);
    }

    public static Mono<Void> write(ServerWebExchange exchange, HttpStatus httpStatus, int code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        try {
            byte[] body = OBJECT_MAPPER.writeValueAsBytes(new ApiError(code, message, null));
            DataBuffer buffer = response.bufferFactory().wrap(body);
            return response.writeWith(Mono.just(buffer));
        } catch (Exception ex) {
            return response.setComplete();
        }
    }
}
