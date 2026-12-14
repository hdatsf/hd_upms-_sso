package com.upms.gateway.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class SpaWebTest {

    @TempDir
    Path webRoot;

    @Test
    void servesIndexAssetsAndSpaFallback() throws IOException {
        Files.writeString(webRoot.resolve("index.html"), "<html>index</html>");
        Files.createDirectories(webRoot.resolve("assets"));
        Files.writeString(webRoot.resolve("assets/app.js"), "console.log(1);");
        SpaWebFilter filter = filter(webRoot);

        MockServerWebExchange root = get("/");
        filter.filter(root, chain(new AtomicBoolean())).block();
        assertThat(root.getResponse().getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(root.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.TEXT_HTML);
        assertThat(root.getResponse().getBodyAsString().block()).isEqualTo("<html>index</html>");

        MockServerWebExchange deepLink = get("/system/user");
        filter.filter(deepLink, chain(new AtomicBoolean())).block();
        assertThat(deepLink.getResponse().getBodyAsString().block()).isEqualTo("<html>index</html>");

        MockServerWebExchange asset = get("/assets/app.js");
        filter.filter(asset, chain(new AtomicBoolean())).block();
        assertThat(asset.getResponse().getHeaders().getContentType().toString()).contains("javascript");
        assertThat(asset.getResponse().getBodyAsString().block()).isEqualTo("console.log(1);");

        MockServerWebExchange missing = get("/assets/missing.js");
        filter.filter(missing, chain(new AtomicBoolean())).block();
        assertThat(missing.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(missing.getResponse().getBodyAsString().block()).contains("\"code\":404");

        MockServerWebExchange favicon = get("/favicon.ico");
        filter.filter(favicon, chain(new AtomicBoolean())).block();
        assertThat(favicon.getResponse().getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void leavesApiAuthActuatorAndSwaggerToGateway() {
        SpaWebFilter filter = filter(webRoot);
        for (String path : new String[]{"/api/system/user/page", "/api", "/auth/login",
                "/actuator/health", "/swagger-ui.html"}) {
            AtomicBoolean called = new AtomicBoolean(false);
            filter.filter(get(path), chain(called)).block();
            assertThat(called).as(path).isTrue();
        }

        AtomicBoolean postCalled = new AtomicBoolean(false);
        filter.filter(MockServerWebExchange.from(
                MockServerHttpRequest.method(HttpMethod.POST, "/system/user")), chain(postCalled)).block();
        assertThat(postCalled).isTrue();
    }

    @Test
    void rejectsPathTraversal() {
        assertThat(SpaResourceResolver.normalize("../secret")).isNull();
        assertThat(SpaResourceResolver.normalize("/../secret")).isNull();
        assertThat(SpaResourceResolver.normalize("/system/user")).isEqualTo("system/user");
        assertThat(SpaResourceResolver.normalize("/")).isEmpty();
    }

    @Test
    void returns503WhenBuildOutputMissing() {
        SpaWebProperties properties = new SpaWebProperties();
        properties.setRoot(webRoot.resolve("missing").toString());
        properties.setIndex("no-such-index.html");
        SpaWebFilter filter = new SpaWebFilter(new SpaResourceResolver(properties), properties);

        MockServerWebExchange exchange = get("/");
        filter.filter(exchange, chain(new AtomicBoolean())).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private SpaWebFilter filter(Path root) {
        SpaWebProperties properties = new SpaWebProperties();
        properties.setRoot(root.toString());
        return new SpaWebFilter(new SpaResourceResolver(properties), properties);
    }

    private MockServerWebExchange get(String path) {
        return MockServerWebExchange.from(MockServerHttpRequest.get(path));
    }

    private WebFilterChain chain(AtomicBoolean called) {
        return exchange -> {
            called.set(true);
            return Mono.empty();
        };
    }
}
