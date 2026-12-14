package com.upms.backend.common.config;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 自定义 DataSource：MySQL 场景在连接池创建前自动创建 utf8mb4 库；
 * test profile 使用 H2，不触发建库。建库失败即启动失败，不静默降级。
 */
@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);
    private static final Pattern MYSQL_URL =
            Pattern.compile("^jdbc:mysql://([^/:]+)(?::(\\d+))?/([^?]+)(?:\\?.*)?$");
    private static final Pattern SAFE_DB_NAME = Pattern.compile("^[A-Za-z0-9_]+$");

    @Bean
    @Primary
    public DataSource dataSource(DataSourceProperties properties, Environment environment) {
        String url = properties.getUrl();
        boolean autoCreate = environment.getProperty("upms.db.auto-create", Boolean.class, true);
        if (autoCreate && url != null && url.startsWith("jdbc:mysql:")) {
            createDatabaseIfAbsent(url, properties.getUsername(), properties.getPassword());
        }
        HikariDataSource dataSource = properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
        dataSource.setPoolName("upms-pool");
        return dataSource;
    }

    private void createDatabaseIfAbsent(String url, String username, String password) {
        Matcher matcher = MYSQL_URL.matcher(url);
        if (!matcher.matches()) {
            throw new IllegalStateException("无法解析 MySQL JDBC URL: " + url);
        }
        String host = matcher.group(1);
        String port = matcher.group(2) == null ? "3306" : matcher.group(2);
        String database = matcher.group(3);
        if (!SAFE_DB_NAME.matcher(database).matches()) {
            throw new IllegalStateException("DB_NAME 只允许字母、数字与下划线");
        }
        String adminUrl = "jdbc:mysql://" + host + ":" + port
                + "/?useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=Asia/Shanghai&forceConnectionTimeZoneToSession=true";
        try (Connection connection = DriverManager.getConnection(adminUrl, username, password);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database
                    + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
            statement.executeUpdate("ALTER DATABASE `" + database
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
            log.info("database bootstrap ok db={} host={} port={}", database, host, port);
        } catch (SQLException ex) {
            throw new IllegalStateException("自动创建数据库失败: " + database, ex);
        }
    }
}
