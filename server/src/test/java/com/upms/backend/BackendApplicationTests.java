package com.upms.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Test
    void contextLoadsWithH2Profile() {
        // The default test profile uses H2 and never calls a real MySQL/Redis.
    }
}
