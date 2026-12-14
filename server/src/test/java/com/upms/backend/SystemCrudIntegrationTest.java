package com.upms.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SystemCrudIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RelationMapper relationMapper;

    @Test
    void userCrudPaginationAndLogicalDelete() throws Exception {
        String token = adminToken();

        JsonNode created = exchange(post("/system/user"), token, Map.of(
                "username", "100001",
                "nickname", "测试用户",
                "deptId", 1,
                "status", 1));
        assertThat(created.get("code").asInt()).isEqualTo(200);
        String userId = created.get("data").get("id").asText();
        assertThat(created.get("data").has("password")).isFalse();

        JsonNode duplicate = exchange(post("/system/user"), token, Map.of(
                "username", "100001", "nickname", "重复", "deptId", 1));
        assertThat(duplicate.get("code").asInt()).isEqualTo(400);
        assertThat(duplicate.get("message").asText()).contains("用户名已存在");

        for (String bad : List.of("12345", "1234567", "12345a", " 123456", "")) {
            JsonNode invalid = exchange(post("/system/user"), token, Map.of(
                    "username", bad, "nickname", "非法", "deptId", 1));
            assertThat(invalid.get("code").asInt()).isEqualTo(400);
            assertThat(invalid.get("message").asText()).contains("用户名");
        }

        JsonNode page = getJson("/system/user/page?current=1&size=5", token);
        assertThat(page.get("code").asInt()).isEqualTo(200);
        assertThat(page.get("data").get("size").asLong()).isEqualTo(5);
        assertThat(page.get("data").get("current").asLong()).isEqualTo(1);
        assertThat(page.get("data").get("total").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(page.get("data").get("records").size()).isLessThanOrEqualTo(5);
        assertThat(page.get("data").get("records").get(0).get("id").isTextual()).isTrue();
        assertThat(page.get("data").get("records").get(0).has("password")).isFalse();

        JsonNode updated = exchange(put("/system/user/" + userId), token, Map.of(
                "username", "100001", "nickname", "改名用户", "deptId", 1, "status", 1));
        assertThat(updated.get("code").asInt()).isEqualTo(200);
        assertThat(getJson("/system/user/" + userId, token).get("data").get("nickname").asText())
                .isEqualTo("改名用户");

        JsonNode rename = exchange(put("/system/user/" + userId), token, Map.of(
                "username", "100009", "nickname", "改名用户", "deptId", 1, "status", 1));
        assertThat(rename.get("code").asInt()).isEqualTo(400);
        assertThat(rename.get("message").asText()).isEqualTo("用户名不可修改");

        JsonNode reset = exchange(put("/system/user/" + userId + "/password/reset"), token, null);
        assertThat(reset.get("code").asInt()).isEqualTo(200);
        JsonNode relogin = login("100001", "123456");
        assertThat(relogin.get("code").asInt()).isEqualTo(200);

        JsonNode assign = exchange(put("/system/user/" + userId + "/roles"), token, Map.of("roleIds", List.of(1)));
        assertThat(assign.get("code").asInt()).isEqualTo(200);
        JsonNode roleIds = getJson("/system/user/" + userId + "/roles", token);
        assertThat(roleIds.get("data").size()).isEqualTo(1);
        assertThat(roleIds.get("data").get(0).asLong()).isEqualTo(1);

        JsonNode deleted = exchange(delete("/system/user/" + userId), token, null);
        assertThat(deleted.get("code").asInt()).isEqualTo(200);
        assertThat(getJson("/system/user/" + userId, token).get("code").asInt()).isEqualTo(400);

        JsonNode recreate = exchange(post("/system/user"), token, Map.of(
                "username", "100001", "nickname", "重建", "deptId", 1));
        assertThat(recreate.get("code").asInt()).isEqualTo(400);
        assertThat(recreate.get("message").asText()).contains("用户名已存在");

        JsonNode deleteAgain = exchange(delete("/system/user/" + userId), token, null);
        assertThat(deleteAgain.get("code").asInt()).isEqualTo(400);
    }

    @Test
    void usernamePreservesLeadingZeros() throws Exception {
        String token = adminToken();
        JsonNode created = exchange(post("/system/user"), token, Map.of(
                "username", "000123", "nickname", "前导零用户", "deptId", 1, "status", 1));
        assertThat(created.get("code").asInt()).isEqualTo(200);
        String userId = created.get("data").get("id").asText();
        JsonNode detail = getJson("/system/user/" + userId, token);
        assertThat(detail.get("data").get("username").asText()).isEqualTo("000123");
    }

    @Test
    void validationAggregatesFieldErrors() throws Exception {
        String token = adminToken();
        JsonNode result = exchange(post("/system/user"), token, Map.of());
        assertThat(result.get("code").asInt()).isEqualTo(400);
        assertThat(result.get("data").isNull()).isTrue();
        assertThat(result.get("message").asText())
                .contains("username")
                .contains("nickname")
                .contains("deptId");
    }

    @Test
    void paginationBoundsAreRejected() throws Exception {
        String token = adminToken();
        assertThat(getJson("/system/user/page?current=1&size=0", token).get("code").asInt()).isEqualTo(400);
        assertThat(getJson("/system/user/page?current=1&size=101", token).get("code").asInt()).isEqualTo(400);
        JsonNode beyond = getJson("/system/user/page?current=99&size=10", token);
        assertThat(beyond.get("code").asInt()).isEqualTo(200);
        assertThat(beyond.get("data").get("records").size()).isZero();
        assertThat(beyond.get("data").get("total").asLong()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void roleCrudAndAssignments() throws Exception {
        String token = adminToken();
        JsonNode created = exchange(post("/system/role"), token, Map.of(
                "roleName", "测试角色", "roleCode", "ROLE_TEST", "status", 1, "remark", "test"));
        assertThat(created.get("code").asInt()).isEqualTo(200);
        String roleId = created.get("data").get("id").asText();

        JsonNode duplicate = exchange(post("/system/role"), token, Map.of(
                "roleName", "重复角色", "roleCode", "ROLE_TEST", "status", 1));
        assertThat(duplicate.get("code").asInt()).isEqualTo(400);
        assertThat(duplicate.get("message").asText()).contains("角色编码已存在");

        JsonNode menus = exchange(put("/system/role/" + roleId + "/menus"), token,
                Map.of("menuIds", List.of(101)));
        assertThat(menus.get("code").asInt()).isEqualTo(200);
        JsonNode menuIds = getJson("/system/role/" + roleId + "/menus", token).get("data");
        List<Long> menuValues = toLongs(menuIds);
        assertThat(menuValues).contains(1L, 101L).doesNotContain(102L);

        JsonNode permissions = exchange(put("/system/role/" + roleId + "/permissions"), token,
                Map.of("permissionIds", List.of(1)));
        assertThat(permissions.get("code").asInt()).isEqualTo(200);
        assertThat(toLongs(getJson("/system/role/" + roleId + "/permissions", token).get("data")))
                .containsExactly(1L);

        JsonNode page = getJson("/system/role/page?roleCode=ROLE_TEST&current=1&size=10", token);
        assertThat(page.get("data").get("total").asLong()).isEqualTo(1);
        assertThat(page.get("data").get("records").get(0).get("roleCode").asText()).isEqualTo("ROLE_TEST");

        JsonNode deleted = exchange(delete("/system/role/" + roleId), token, null);
        assertThat(deleted.get("code").asInt()).isEqualTo(200);
        JsonNode list = getJson("/system/role/list", token);
        assertThat(list.get("data").findValuesAsText("roleCode")).doesNotContain("ROLE_TEST");
    }

    @Test
    void deptTreeAndDeleteConstraints() throws Exception {
        String token = adminToken();
        JsonNode rootTree = getJson("/system/dept/tree", token);
        assertThat(rootTree.get("code").asInt()).isEqualTo(200);
        assertThat(rootTree.get("data").get(0).get("deptName").asText()).isEqualTo("默认部门");

        JsonNode child = exchange(post("/system/dept"), token, Map.of(
                "parentId", 1, "deptName", "研发部", "sort", 1));
        assertThat(child.get("code").asInt()).isEqualTo(200);
        String childId = child.get("data").get("id").asText();

        JsonNode sameName = exchange(post("/system/dept"), token, Map.of(
                "parentId", 1, "deptName", "研发部"));
        assertThat(sameName.get("code").asInt()).isEqualTo(400);
        assertThat(sameName.get("message").asText()).contains("部门名称已存在");

        JsonNode deleteParent = exchange(delete("/system/dept/1"), token, null);
        assertThat(deleteParent.get("code").asInt()).isEqualTo(400);
        assertThat(deleteParent.get("message").asText()).contains("存在子部门");

        assertThat(exchange(delete("/system/dept/" + childId), token, null).get("code").asInt()).isEqualTo(200);

        JsonNode empty = exchange(post("/system/dept"), token, Map.of("parentId", 1, "deptName", "空部门"));
        String emptyId = empty.get("data").get("id").asText();
        assertThat(exchange(delete("/system/dept/" + emptyId), token, null).get("code").asInt()).isEqualTo(200);

        JsonNode deleteDefault = exchange(delete("/system/dept/1"), token, null);
        assertThat(deleteDefault.get("code").asInt()).isEqualTo(400);
        assertThat(deleteDefault.get("message").asText()).contains("部门下存在用户");
    }

    @Test
    void menuTreeAndHierarchyConstraints() throws Exception {
        String token = adminToken();
        JsonNode tree = getJson("/system/menu/tree", token);
        assertThat(tree.get("code").asInt()).isEqualTo(200);
        assertThat(tree.get("data")).hasSize(1);
        assertThat(tree.get("data").get(0).get("children")).hasSize(5);
        assertThat(countButtons(tree.get("data").get(0))).isEqualTo(25);

        JsonNode deleteParent = exchange(delete("/system/menu/101"), token, null);
        assertThat(deleteParent.get("code").asInt()).isEqualTo(400);
        assertThat(deleteParent.get("message").asText()).isEqualTo("存在子节点，无法删除");

        JsonNode missingPath = exchange(post("/system/menu"), token, Map.of(
                "parentId", 0, "menuName", "新目录", "menuType", "M"));
        assertThat(missingPath.get("code").asInt()).isEqualTo(400);
        assertThat(missingPath.get("message").asText()).contains("路由地址");

        JsonNode missingComponent = exchange(post("/system/menu"), token, Map.of(
                "parentId", 1, "menuName", "新菜单", "menuType", "C", "path", "/system/new"));
        assertThat(missingComponent.get("code").asInt()).isEqualTo(400);
        assertThat(missingComponent.get("message").asText()).contains("组件路径");

        JsonNode validButton = exchange(post("/system/menu"), token, Map.of(
                "parentId", 101, "menuName", "用户查询按钮", "menuType", "F",
                "perms", "system:user:list"));
        assertThat(validButton.get("code").asInt()).isEqualTo(200);
        String buttonId = validButton.get("data").get("id").asText();
        assertThat(exchange(delete("/system/menu/" + buttonId), token, null).get("code").asInt()).isEqualTo(200);

        JsonNode wrongPerm = exchange(post("/system/menu"), token, Map.of(
                "parentId", 101, "menuName", "错误按钮", "menuType", "F",
                "perms", "system:role:list"));
        assertThat(wrongPerm.get("code").asInt()).isEqualTo(400);
        assertThat(wrongPerm.get("message").asText()).contains("权限码");
    }

    @Test
    void deletingAssignedMenuCleansRoleMenuBinding() throws Exception {
        String token = adminToken();
        JsonNode dir = exchange(post("/system/menu"), token, Map.of(
                "parentId", 0, "menuName", "临时目录", "menuType", "M",
                "path", "/system/tmp", "sort", 90));
        assertThat(dir.get("code").asInt()).isEqualTo(200);
        long dirId = dir.get("data").get("id").asLong();

        JsonNode menu = exchange(post("/system/menu"), token, Map.of(
                "parentId", dirId, "menuName", "临时页面", "menuType", "C",
                "path", "/system/tmp/page", "component", "system/tmp", "sort", 1));
        assertThat(menu.get("code").asInt()).isEqualTo(200);
        long menuId = menu.get("data").get("id").asLong();

        assertThat(exchange(put("/system/role/1/menus"), token, Map.of("menuIds", List.of(menuId)))
                .get("code").asInt()).isEqualTo(200);
        assertThat(toLongs(getJson("/system/role/1/menus", token).get("data"))).contains(menuId);

        assertThat(exchange(delete("/system/menu/" + menuId), token, null).get("code").asInt()).isEqualTo(200);

        List<Long> remaining = toLongs(getJson("/system/role/1/menus", token).get("data"));
        assertThat(remaining).doesNotContain(menuId);

        // 回显 ids 再次保存不应失败（历史缺陷：残留已删除 menu_id 导致 400）
        JsonNode resave = exchange(put("/system/role/1/menus"), token, Map.of("menuIds", remaining));
        assertThat(resave.get("code").asInt()).isEqualTo(200);

        assertThat(exchange(delete("/system/menu/" + dirId), token, null).get("code").asInt()).isEqualTo(200);
    }

    @Test
    void builtinRoleCannotBeDisabledOrDeleted() throws Exception {
        String token = adminToken();
        JsonNode disable = exchange(put("/system/role/1/status"), token, Map.of("status", 0));
        assertThat(disable.get("code").asInt()).isEqualTo(400);
        assertThat(disable.get("message").asText()).contains("内置超级管理员角色");

        JsonNode rename = exchange(put("/system/role/1"), token, Map.of(
                "roleName", "超级管理员", "roleCode", "SUPER_ADMIN_X", "status", 1));
        assertThat(rename.get("code").asInt()).isEqualTo(400);
        assertThat(rename.get("message").asText()).contains("内置超级管理员角色");

        JsonNode remove = exchange(delete("/system/role/1"), token, null);
        assertThat(remove.get("code").asInt()).isEqualTo(400);
        assertThat(remove.get("message").asText()).contains("内置超级管理员角色");

        JsonNode unassignSelf = exchange(put("/system/user/1/roles"), token, Map.of("roleIds", List.of()));
        assertThat(unassignSelf.get("code").asInt()).isEqualTo(400);
        assertThat(unassignSelf.get("message").asText()).contains("不能移除当前登录账号的全部角色");
    }

    @Test
    void resetPasswordRevokesRefreshTokens() throws Exception {
        String token = adminToken();
        JsonNode created = exchange(post("/system/user"), token, Map.of(
                "username", "100002", "nickname", "会话用户", "deptId", 1, "password", "abc123"));
        assertThat(created.get("code").asInt()).isEqualTo(200);
        String userId = created.get("data").get("id").asText();

        JsonNode login = login("100002", "abc123");
        assertThat(login.get("code").asInt()).isEqualTo(200);
        String refreshToken = login.get("data").get("refreshToken").asText();

        assertThat(exchange(put("/system/user/" + userId + "/password/reset"), token, null)
                .get("code").asInt()).isEqualTo(200);

        JsonNode refresh = exchange(post("/auth/refresh"), null, Map.of("refreshToken", refreshToken));
        assertThat(refresh.get("code").asInt()).isEqualTo(401);

        JsonNode relogin = login("100002", "123456");
        assertThat(relogin.get("code").asInt()).isEqualTo(200);
    }

    @Test
    void permissionCrudAndDeleteConstraints() throws Exception {
        String token = adminToken();
        JsonNode created = exchange(post("/system/permission"), token, Map.of(
                "code", "test:demo:list", "name", "测试查询", "menuId", 101));
        assertThat(created.get("code").asInt()).isEqualTo(200);
        String permissionId = created.get("data").get("id").asText();
        assertThat(created.get("data").get("menuName").asText()).isEqualTo("用户管理");

        JsonNode duplicate = exchange(post("/system/permission"), token, Map.of(
                "code", "test:demo:list", "name", "重复", "menuId", 101));
        assertThat(duplicate.get("code").asInt()).isEqualTo(400);
        assertThat(duplicate.get("message").asText()).contains("权限码已存在");

        JsonNode wrongMenu = exchange(post("/system/permission"), token, Map.of(
                "code", "test:demo:add", "name", "错误菜单", "menuId", 10101));
        assertThat(wrongMenu.get("code").asInt()).isEqualTo(400);

        JsonNode updated = exchange(put("/system/permission/" + permissionId), token, Map.of(
                "code", "test:demo:list", "name", "测试查询改", "menuId", 101));
        assertThat(updated.get("code").asInt()).isEqualTo(200);

        JsonNode page = getJson("/system/permission/page?code=test:demo&current=1&size=10", token);
        assertThat(page.get("data").get("total").asLong()).isEqualTo(1);
        assertThat(page.get("data").get("records").get(0).get("name").asText()).isEqualTo("测试查询改");

        JsonNode menuOptions = getJson("/system/permission/menu-options", token);
        assertThat(menuOptions.get("data")).hasSize(5);

        assertThat(exchange(delete("/system/permission/" + permissionId), token, null).get("code").asInt())
                .isEqualTo(200);

        JsonNode bound = exchange(delete("/system/permission/1"), token, null);
        assertThat(bound.get("code").asInt()).isEqualTo(400);
        assertThat(bound.get("message").asText()).contains("已绑定角色");

        JsonNode referencedPermission = exchange(post("/system/permission"), token, Map.of(
                "code", "test:menu:ref", "name", "菜单引用权限", "menuId", 101));
        String referencedPermissionId = referencedPermission.get("data").get("id").asText();
        JsonNode referencedButton = exchange(post("/system/menu"), token, Map.of(
                "parentId", 101, "menuName", "引用按钮", "menuType", "F",
                "perms", "test:menu:ref"));
        String referencedButtonId = referencedButton.get("data").get("id").asText();

        JsonNode referenced = exchange(delete("/system/permission/" + referencedPermissionId), token, null);
        assertThat(referenced.get("code").asInt()).isEqualTo(400);
        assertThat(referenced.get("message").asText()).contains("被菜单引用");

        assertThat(exchange(delete("/system/menu/" + referencedButtonId), token, null).get("code").asInt())
                .isEqualTo(200);
        assertThat(exchange(delete("/system/permission/" + referencedPermissionId), token, null).get("code").asInt())
                .isEqualTo(200);
    }

    @Test
    void adminHasNoHardcodedPrivilege() throws Exception {
        String token = adminToken();
        assertThat(getJson("/system/user/page?current=1&size=10", token).get("code").asInt()).isEqualTo(200);

        relationMapper.deactivateUserRoles(1L, 0L);
        JsonNode denied = getJson("/system/user/page?current=1&size=10", token);
        assertThat(denied.get("code").asInt()).isEqualTo(403);
        assertThat(getJson("/auth/userinfo", token).get("data").get("permissions").size()).isZero();

        relationMapper.restoreUserRole(1L, 1L, 0L);
        assertThat(getJson("/system/user/page?current=1&size=10", token).get("code").asInt()).isEqualTo(200);
    }

    @Test
    void rbacReturns403AndFiltersMenusAndButtons() throws Exception {
        String token = adminToken();
        JsonNode user = exchange(post("/system/user"), token, Map.of(
                "username", "200001", "nickname", "只读用户", "deptId", 1, "status", 1));
        String userId = user.get("data").get("id").asText();

        JsonNode role = exchange(post("/system/role"), token, Map.of(
                "roleName", "只读角色", "roleCode", "ROLE_READONLY", "status", 1));
        String roleId = role.get("data").get("id").asText();

        assertThat(exchange(put("/system/role/" + roleId + "/permissions"), token,
                Map.of("permissionIds", List.of(1))).get("code").asInt()).isEqualTo(200);
        assertThat(exchange(put("/system/role/" + roleId + "/menus"), token,
                Map.of("menuIds", List.of(101))).get("code").asInt()).isEqualTo(200);
        assertThat(exchange(put("/system/user/" + userId + "/roles"), token,
                Map.of("roleIds", List.of(Long.valueOf(roleId)))).get("code").asInt()).isEqualTo(200);

        String readOnlyToken = login("200001", "123456").get("data").get("accessToken").asText();
        assertThat(getJson("/system/user/page?current=1&size=10", readOnlyToken).get("code").asInt())
                .isEqualTo(200);
        JsonNode denied = exchange(post("/system/user"), readOnlyToken, Map.of(
                "username", "200002", "nickname", "越权", "deptId", 1));
        assertThat(denied.get("code").asInt()).isEqualTo(403);
        assertThat(denied.get("message").asText()).isEqualTo("无操作权限");
        assertThat(getJson("/system/role/page", readOnlyToken).get("code").asInt()).isEqualTo(403);

        JsonNode info = getJson("/auth/userinfo", readOnlyToken);
        assertThat(info.get("data").get("permissions").size()).isEqualTo(1);
        assertThat(info.get("data").get("permissions").get(0).asText()).isEqualTo("system:user:list");

        JsonNode menus = getJson("/auth/menus", readOnlyToken);
        assertThat(menus.get("data")).hasSize(1);
        JsonNode system = menus.get("data").get(0);
        assertThat(system.get("children")).hasSize(1);
        assertThat(system.get("children").get(0).get("menuName").asText()).isEqualTo("用户管理");
        assertThat(system.get("children").get(0).get("children")).hasSize(1);
        assertThat(system.get("children").get(0).get("children").get(0).get("perms").asText())
                .isEqualTo("system:user:list");
    }

    private String adminToken() throws Exception {
        JsonNode login = login("admin", "admin123");
        return login.get("data").get("accessToken").asText();
    }

    private JsonNode login(String username, String password) throws Exception {
        return exchange(post("/auth/login"), null, Map.of("username", username, "password", password));
    }

    private JsonNode getJson(String path, String token) throws Exception {
        return exchange(get(path), token, null);
    }

    private JsonNode exchange(MockHttpServletRequestBuilder builder, String token, Object body) throws Exception {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(body));
        }
        String response = mockMvc.perform(builder)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(response);
    }

    private List<Long> toLongs(JsonNode array) {
        List<Long> values = new ArrayList<>();
        array.forEach(node -> values.add(node.asLong()));
        return values;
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
