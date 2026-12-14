package com.upms.gateway.error;

import com.upms.gateway.support.GatewayResponses;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 下游不可达、超时或未捕获异常统一转换为 500 JSON；404 路由不匹配保留 404。
 * 不返回异常 message/堆栈/SQL。
 */
@Component
@Order(-2)
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorWebExceptionHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        if (ex instanceof ResponseStatusException statusException) {
            int status = statusException.getStatusCode().value();
            if (status == HttpStatus.NOT_FOUND.value()) {
                return GatewayResponses.notFound(exchange);
            }
            if (statusException.getStatusCode().is4xxClientError()) {
                return GatewayResponses.write(exchange, HttpStatus.OK, status, "请求不合法");
            }
        }
        log.error("Gateway request failed: {} {}", exchange.getRequest().getMethod(),
                exchange.getRequest().getURI().getPath(), ex);
        return GatewayResponses.internalError(exchange);
    }
}
