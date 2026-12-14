package com.upms.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminLoginRefreshAndUserInfo() throws Exception {
        JsonNode login = login("admin", "admin123");
        assertThat(login.get("code").asInt()).isEqualTo(200);
        String access = login.get("data").get("accessToken").asText();
        String refresh = login.get("data").get("refreshToken").asText();
        assertThat(access).isNotBlank();
        assertThat(refresh).isNotBlank();
        assertThat(login.get("data").get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(login.get("data").get("expiresIn").asLong()).isEqualTo(1800);
        assertThat(login.get("data").get("refreshExpiresIn").asLong()).isEqualTo(86400);

        JsonNode info = getJson("/auth/userinfo", access);
        assertThat(info.get("code").asInt()).isEqualTo(200);
        assertThat(info.get("data").get("username").asText()).isEqualTo("admin");
        assertThat(info.get("data").get("permissions")).hasSize(25);
        assertThat(info.get("data").get("roles").get(0).get("roleCode").asText()).isEqualTo("SUPER_ADMIN");
        assertThat(info.get("data").has("password")).isFalse();

        JsonNode menus = getJson("/auth/menus", access);
        assertThat(menus.get("code").asInt()).isEqualTo(200);
        assertThat(menus.get("data")).hasSize(1);
        JsonNode root = menus.get("data").get(0);
        assertThat(root.get("menuName").asText()).isEqualTo("系统管理");
        assertThat(root.get("children")).hasSize(5);
        assertThat(countButtons(root)).isEqualTo(25);
    }

    @Test
    void refreshDoesNotRotateRefreshToken() throws Exception {
        JsonNode login = login("admin", "admin123");
        String access1 = login.get("data").get("accessToken").asText();
        String refresh = login.get("data").get("refreshToken").asText();

        JsonNode first = refresh(refresh);
        assertThat(first.get("code").asInt()).isEqualTo(200);
        String access2 = first.get("data").get("accessToken").asText();
        assertThat(access2).isNotEqualTo(access1);
        assertThat(first.get("data").get("refreshToken").asText()).isEqualTo(refresh);

        JsonNode second = refresh(refresh);
        assertThat(second.get("code").asInt()).isEqualTo(200);
        assertThat(second.get("data").get("refreshToken").asText()).isEqualTo(refresh);
        assertThat(second.get("data").get("accessToken").asText()).isNotEqualTo(access2);

        assertThat(getJson("/auth/userinfo", access2).get("code").asInt()).isEqualTo(200);
        assertThat(getJson("/auth/userinfo", access1).get("code").asInt()).isEqualTo(200);
    }

    @Test
    void loginFailuresReturnUnifiedBusinessErrors() throws Exception {
        JsonNode wrong = login("admin", "wrong-password");
        assertThat(wrong.get("code").asInt()).isEqualTo(400);
        assertThat(wrong.get("message").asText()).isEqualTo("用户名或密码错误");
        assertThat(wrong.get("data").isNull()).isTrue();

        JsonNode missing = login("not-exists", "whatever");
        assertThat(missing.get("code").asInt()).isEqualTo(400);
        assertThat(missing.get("message").asText()).isEqualTo("用户名或密码错误");
    }

    @Test
    void missingOrForgedTokenReturns401() throws Exception {
        JsonNode missing = getJson("/auth/userinfo", null);
        assertThat(missing.get("code").asInt()).isEqualTo(401);
        assertThat(missing.get("message").asText()).isEqualTo("未登录或登录已过期");
        assertThat(missing.get("data").isNull()).isTrue();

        JsonNode forged = getJson("/auth/userinfo", "abc.def.ghi");
        assertThat(forged.get("code").asInt()).isEqualTo(401);
    }

    @Test
    void logoutOnlyInvalidatesCurrentClient() throws Exception {
        JsonNode sessionA = login("admin", "admin123");
        String accessA = sessionA.get("data").get("accessToken").asText();
        String refreshA = sessionA.get("data").get("refreshToken").asText();
        JsonNode sessionB = login("admin", "admin123");
        String accessB = sessionB.get("data").get("accessToken").asText();
        String refreshB = sessionB.get("data").get("refreshToken").asText();

        JsonNode logout = postJson("/auth/logout", accessA, null);
        assertThat(logout.get("code").asInt()).isEqualTo(200);

        assertThat(getJson("/auth/userinfo", accessA).get("code").asInt()).isEqualTo(401);
        assertThat(refresh(refreshA).get("code").asInt()).isEqualTo(401);

        assertThat(getJson("/auth/userinfo", accessB).get("code").asInt()).isEqualTo(200);
        assertThat(refresh(refreshB).get("code").asInt()).isEqualTo(200);
    }

    private JsonNode login(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        return postJson("/auth/login", null, body);
    }

    private JsonNode refresh(String refreshToken) throws Exception {
        return postJson("/auth/refresh", null,
                objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken)));
    }

    private JsonNode getJson(String path, String accessToken) throws Exception {
        var request = get(path);
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        String body = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(body);
    }

    private JsonNode postJson(String path, String accessToken, String body) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON);
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        if (body != null) {
            request.content(body);
        }
        String response = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(response);
    }

    private int countButtons(JsonNode node) {
        int count = 0;
        List<JsonNode> queue = new ArrayList<>();
        queue.add(node);
        while (!queue.isEmpty()) {
            JsonNode current = queue.remove(0);
            if ("F".equals(current.path("menuType").asText())) {
                count++;
            }
            current.path("children").forEach(queue::add);
        }
        return count;
    }
}
