package com.upms.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class SwaggerBlockFilterTest {

    private final SwaggerBlockFilter filter = new SwaggerBlockFilter();

    @Test
    void blocksSwaggerPathsWithAndWithoutApiPrefix() {
        List<String> blocked = List.of(
                "/swagger-ui.html",
                "/swagger-ui/index.html",
                "/v3/api-docs",
                "/v3/api-docs/swagger-config",
                "/webjars/springfox.js",
                "/api/swagger-ui.html",
                "/api/swagger-ui/index.html",
                "/api/v3/api-docs",
                "/api/v3/api-docs/swagger-config",
                "/api/webjars/springfox.js");

        for (String path : blocked) {
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(path).build());
            AtomicBoolean called = new AtomicBoolean(false);
            GatewayFilterChain chain = e -> {
                called.set(true);
                return Mono.empty();
            };

            filter.filter(exchange, chain).block();

            assertThat(called).as(path).isFalse();
            assertThat(exchange.getResponse().getStatusCode().value()).as(path).isEqualTo(404);
            assertThat(exchange.getResponse().getBodyAsString().block()).as(path).contains("\"code\":404");
        }
    }

    @Test
    void allowsNormalApiPaths() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/system/user/page").build());
        AtomicBoolean called = new AtomicBoolean(false);

        filter.filter(exchange, e -> {
            called.set(true);
            return Mono.empty();
        }).block();

        assertThat(called).isTrue();
    }

    @Test
    void responseBodyHasNoDataLeak() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v3/api-docs").build());

        filter.filter(exchange, e -> Mono.empty()).block();

        assertThat(exchange.getResponse().getBodyAsString().block())
                .isEqualTo("{\"code\":404,\"message\":\"资源不存在\",\"data\":null}");
    }
}
