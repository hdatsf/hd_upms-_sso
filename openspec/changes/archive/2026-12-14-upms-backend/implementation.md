# upms-backend 实现说明

> **修复轮次校正（2026-12-14）**：本文件记录的是当时节点的执行事实。后续全栈缺陷修复轮次按需求与已批准 design §1.3/D-02/D-03 完成校正：
> 默认端口统一为 gateway 7000 / server 7001 / web 8000；物理目录改为 `server/`、`web/`（父 pom 聚合 gateway、server）；
> 前端由 Vite 5 + React Router 6 迁移为 `@umijs/max` 4.4.12（Umi4，不使用 Vite），`web/config/config.ts` 配置 `/api` 代理 7000、
> Axios 基址默认 `/api`；删除 `docker-compose.yml`。历史段落中的 8081/8080/5173、Vite 与 `backend/`、`frontend/` 仅代表当时状态。


## Change id 与目录

- Change id：`upms-backend`
- 目录：`openspec/changes/upms-backend/`
- 状态：proposal / design / specs / tasks 全部完成，`openspec validate --strict` 通过。

## 改动文件清单

### 后端主代码

- `server/src/main/java/com/upms/backend/common/`：`api`（Result/PageResult/PageQuery/StatusRequest）、`exception`（BusinessException/ForbiddenException/GlobalExceptionHandler）、`config`（Jackson/MyBatis-Plus/审计/数据源/TokenStore/WebMvc）、`security`（AuthContext/RequiresPerm/LoginOnly/JwtAuthenticationFilter/PermissionInterceptor）、`entity/BaseEntity`。
- `server/src/main/java/com/upms/backend/auth/`：AuthController、AuthService、JwtService、TokenStore/RedisTokenStore/InMemoryTokenStore、登录/刷新 DTO 与 VO。
- `server/src/main/java/com/upms/backend/system/`：user、role、menu、dept、permission 的 controller/service/mapper/entity/dto/vo；`rbac/mapper/RelationMapper`。
- `server/src/main/java/com/upms/backend/config/SecurityConfig.java`：无状态基线 + BCrypt；认证与授权由自定义过滤器/拦截器完成。

### 资源与测试

- `server/src/main/resources/db/mysql/{schema.sql,data.sql}`：MySQL 8 建表与种子。
- `server/src/test/resources/db/h2/{schema.sql,data.sql}`：H2 test 建表与幂等种子。
- `server/src/test/resources/application-test.yml`：H2、memory TokenStore、关闭自动建库。
- `server/src/test/java/com/upms/backend/`：AuthIntegrationTest、SystemCrudIntegrationTest、SeedDataTest。
- `sql/schema.sql`、`sql/data.sql`：与 MySQL classpath 脚本逐字一致的留存副本。
- `README.md`、`sql/README.md`：启动、自动初始化、接口、默认账号与测试说明。

### 未改动

- 未改 `gateway/`、`web/`；未 push、未合并、未创建 PR。

## 关键决策

1. **初始化方式**：Spring `spring.sql.init` + 自定义 `DataSourceConfig` 自动建库，而非 Flyway；原因是本地依赖仓库无 Flyway 构件，需求允许启动初始化脚本。脚本使用 `IF NOT EXISTS` / `ON DUPLICATE KEY UPDATE` / H2 `MERGE` 保证幂等。
2. **认证边界**：`JwtAuthenticationFilter` 作为最高优先级 Servlet Filter 独立校验 access；Spring Security URL 级全部放行，避免默认 401/403 破坏统一业务响应；`PermissionInterceptor` 负责 `@RequiresPerm`，`/system/**` 未声明权限 fail closed。
3. **Token 语义**：refresh 不轮换、不延长 TTL；access 的 `sid` 继承 refresh 的 jti；登出只黑名单当前 access 并删除当前端 refresh。
4. **逻辑删除**：8 表统一 `deleted`；关联表重新授权先恢复既有行，再插入缺失行；username/roleCode/permissionCode 单列唯一，删除后不可复用。
5. **响应契约**：`Long` 包装类型序列化为字符串，分页 `long` 保持数字，`data:null` 始终输出；时间统一 `yyyy-MM-dd HH:mm:ss`。

## 执行命令与真实结果

| 命令 | 结果 |
|---|---|
| `cd backend && mvn test` | BUILD SUCCESS；Tests run: 17, Failures: 0, Errors: 0, Skipped: 0 |
| `cd backend && mvn -q -DskipTests package` | BUILD SUCCESS；生成 `target/upms-backend-1.0.0-SNAPSHOT.jar` |
| `SERVER_PORT=18080 DB_NAME=upms_verify java -jar target/upms-backend-1.0.0-SNAPSHOT.jar` | 启动成功；日志 `database bootstrap ok db=upms_verify` |
| `POST /auth/login` admin/admin123 | `code=200`，access/refresh/expiresIn/refreshExpiresIn 正确 |
| 经网关 `/api/auth/login`、`/api/auth/userinfo`、`/api/system/user/page` | 均 `code=200`；userinfo 25 个权限码；swagger 经网关 404 |
| MySQL 写链路：角色→菜单/权限、用户→角色、删除 | 均 `code=200`；菜单回显自动补齐父 M；删除后用户列表恢复 admin |
| 同库再次启动 | 启动成功，用户 total=1、菜单 1 根 + 5 C，无重复种子 |
| `openspec validate upms-backend --strict` | `Change 'upms-backend' is valid` |
| `openspec status --change upms-backend` | `Progress: 4/4 artifacts complete` |

## 未完成项、风险与需人工确认

- 网关 JWT 校验、Redis 黑名单前置校验、Swagger 显式阻断、前端页面与动态菜单属于后续节点；本节点未修改。
- 未实现登录失败锁定、图形验证码、数据范围过滤。
- access 黑名单只覆盖当前端；同端旧 access 自然过期前仍有效，符合需求已确认的残余风险。
- 权限码 code 变更不会自动同步 F 菜单 `perms` 与接口注解；需运维先解绑再改/删。
- 生产必须覆盖 `JWT_SECRET`、数据库/Redis 凭据并重置 admin 默认密码。
