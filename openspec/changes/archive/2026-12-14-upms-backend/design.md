# Design

## Context

详细设计见运行工作区 `design.md`（§4 认证、§5 RBAC、§6 接口、§7 数据、§8 后端）。脚手架已提供 `server/` 模块、Spring Boot 3.3.1/MyBatis-Plus/JJWT/H2 依赖、统一 `Result` 与 H2 test profile 基线；本变更只改 `server/`、`sql/` 与 OpenSpec 文档，不改 `gateway/`、`web/`。

## Goals / Non-Goals

**Goals:**

- 在 `com.upms.backend` 内实现认证、RBAC、五个系统管理模块的完整后端行为。
- 测试完全基于 H2 + 内存 TokenStore，`mvn test` 不依赖 MySQL/Redis。
- 生产默认配置连接本机 MySQL/Redis，并支持环境变量覆盖与启动自动建库建表。

**Non-Goals:**

- 不实现网关 JWT 过滤、前端页面与动态路由。
- 不实现登录失败锁定、图形验证码、数据范围（数据权限）过滤。
- 不引入 Flyway 新依赖；采用 Spring `spring.sql.init` + 自定义 DataSource 引导建库，满足“Flyway 或启动初始化脚本二选一”。

## Decisions

1. **配置初始化方式**：使用 `spring.sql.init` 执行 `db/mysql|h2` 下的 schema/data 脚本；MySQL 场景由自定义 `DataSource` 在创建连接池前执行 `CREATE DATABASE IF NOT EXISTS upms`。备选 Flyway 未采用，原因是当前离线依赖仓库没有 Flyway 构件，且需求允许启动初始化脚本。
2. **TokenStore 抽象**：生产 `RedisTokenStore` 使用 `StringRedisTemplate`；test profile 使用 `InMemoryTokenStore`。切换由 `upms.token-store` 控制，避免测试依赖 Redis。
3. **鉴权落点**：`JwtAuthenticationFilter` 作为最高优先级 Servlet Filter 完成 access 验签、黑名单、用户状态与 RBAC 上下文写入；`PermissionInterceptor` 读取 `@RequiresPerm` / `@LoginOnly`。Spring Security 只保留无状态基线与 `BCryptPasswordEncoder`，URL 级全部放行，避免与自定义 401/403 契约冲突。
4. **响应契约**：业务异常统一返回 HTTP 200 + `Result`；未映射路径返回 HTTP 404 JSON。Jackson 全局把 `Long` 包装类型序列化为字符串，分页 `long` 保持数字，`data:null` 始终输出。
5. **逻辑删除与关联恢复**：8 张表统一 `deleted`；关联表唯一索引只覆盖业务对。重新授权时先 `UPDATE ... SET deleted=0` 恢复既有行，影响 0 行才插入。
6. **管理员语义**：admin 仅由种子数据创建，登录入口不校验 6 位数字；API 创建/编辑用户仍强制 `^[0-9]{6}$`，不存在任何 admin 特权分支。

## Risks / Trade-offs

- [启动脚本非版本化] → 脚本全部使用 `IF NOT EXISTS` / `ON DUPLICATE KEY UPDATE` / H2 `MERGE`，重复启动幂等；后续结构变更需追加脚本并在 README 说明。
- [自定义 Filter 绕过 Spring Security 授权] → `PermissionInterceptor` 对 `/system/**` 未声明权限的接口 fail closed；所有控制器方法显式标注权限码。
- [MySQL 建库需要权限] → 提供 `UPMS_DB_AUTO_CREATE=false` 关闭自动建库，由 DBA 预建；建库失败启动即失败，不静默降级。
- [access 黑名单只覆盖当前端] → 与需求 §4.5 一致，已知残余风险为同端旧 access 自然过期前仍有效。

## Migration Plan

1. 新增 H2/MySQL schema 与 seed 资源，并同步到 `sql/schema.sql`、`sql/data.sql`。
2. 启动后端时自动建库、建表、灌种子；重复启动不重复写入。
3. 回滚只需停服并回退代码；数据库表与种子为新增，不影响既有 `gateway`。

## Open Questions

无。认证、RBAC、CRUD 行为均按 `design.md` 与已确认澄清实现。
