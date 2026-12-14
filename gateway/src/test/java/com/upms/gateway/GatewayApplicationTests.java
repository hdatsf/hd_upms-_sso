package com.upms.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "upms.blacklist.store=memory")
class GatewayApplicationTests {

    @Test
    void contextLoads() {
        // Verifies routes, CORS, JWT verifier, blacklist and filters can be bound.
    }
}
