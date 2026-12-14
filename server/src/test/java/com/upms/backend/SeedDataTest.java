package com.upms.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SeedDataTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void seedDataMatchesContract() {
        assertThat(count("sys_dept")).isEqualTo(1);
        assertThat(count("sys_role")).isEqualTo(1);
        assertThat(count("sys_user")).isEqualTo(1);
        assertThat(count("sys_permission")).isEqualTo(25);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE menu_type = 'M'", Long.class)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE menu_type = 'C'", Long.class)).isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_menu WHERE menu_type = 'F'", Long.class)).isEqualTo(25);
        assertThat(count("sys_user_role")).isEqualTo(1);
        assertThat(count("sys_role_menu")).isEqualTo(6);
        assertThat(count("sys_role_permission")).isEqualTo(25);

        String hash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        assertThat(hash).startsWith("$2");
        assertThat(hash).isNotEqualTo("admin123");
        assertThat(passwordEncoder.matches("admin123", hash)).isTrue();

        assertThat(jdbcTemplate.queryForObject(
                "SELECT role_code FROM sys_role WHERE id = 1", String.class)).isEqualTo("SUPER_ADMIN");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_role_permission WHERE role_id = 1 AND deleted = 0", Long.class))
                .isEqualTo(25);
    }

    private long count(String table) {
        Long value = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return value == null ? 0 : value;
    }
}
