# upms-gateway 实现记录

> **修复轮次校正（2026-12-14）**：本文件记录的是当时节点的执行事实。后续全栈缺陷修复轮次按需求与已批准 design §1.3/D-02/D-03 完成校正：
> 默认端口统一为 gateway 7000 / server 7001 / web 8000；物理目录改为 `server/`、`web/`（父 pom 聚合 gateway、server）；
> 前端由 Vite 5 + React Router 6 迁移为 `@umijs/max` 4.4.12（Umi4，不使用 Vite），`web/config/config.ts` 配置 `/api` 代理 7000、
> Axios 基址默认 `/api`；删除 `docker-compose.yml`。历史段落中的 8081/8080/5173、Vite 与 `backend/`、`frontend/` 仅代表当时状态。


## 1. Change

- change id：`upms-gateway`
- 目录：`openspec/changes/upms-gateway/`
- 状态：proposal / specs / design / tasks 4/4 complete
- 校验：`openspec validate upms-gateway --strict` → `Change 'upms-gateway' is valid`

## 2. 改动文件清单

### 2.1 配置与依赖

- `gateway/pom.xml`：新增 JJWT 0.12.6（api/impl/jackson）、`spring-boot-starter-data-redis`、`reactor-test`（test）。
- `gateway/src/main/resources/application.yml`：8081 端口、两条路由、Redis、JWT、白名单、CORS、Swagger 隔离、health 配置。
- `gateway/src/main/java/com/upms/gateway/config/CorsConfig.java`：允许 5173、方法/头/预检缓存。

### 2.2 安全与过滤

- `security/JwtVerifier.java`：HS256 验签、`iss`、`typ=access`、`jti`/`sid`、过期校验、密钥长度 fail fast。
- `security/TokenClaims.java`：只读 claim。
- `security/BlacklistChecker.java`、`RedisBlacklistChecker.java`、`InMemoryBlacklistChecker.java`：黑名单接口与两种实现。
- `filter/AuthGlobalFilter.java`：白名单、OPTIONS、Bearer 解析、401/500、身份头清洗。
- `filter/SwaggerBlockFilter.java`：文档路径 404，含 `/api` 变体。
- `filter/RequestIdFilter.java`：`X-Request-Id` 生成/透传。
- `error/GatewayErrorWebExceptionHandler.java`：下游异常统一 500 JSON。
- `support/ApiError.java`、`support/GatewayResponses.java`：统一错误体与响应写出。

### 2.3 测试

- `security/JwtVerifierTest.java`（7）
- `security/AuthTestTokens.java`（测试辅助）
- `filter/AuthGlobalFilterTest.java`（9）
- `filter/SwaggerBlockFilterTest.java`（3）
- `GatewayApplicationTests.java`（上下文加载，内存黑名单）

### 2.4 OpenSpec

- `proposal.md`、`design.md`、`tasks.md`
- `specs/gateway-auth/spec.md`、`specs/gateway-routing/spec.md`
- `implementation.md`（本文件）

另更新根目录 `README.md` 的网关说明（启动、白名单、CORS、Swagger、安全约束）；未修改 `server/`、`web/`。

## 3. 关键决策与取舍

1. **GlobalFilter 而非 Spring Security**：网关为 WebFlux，`GlobalFilter + Ordered` 足以在路由前完成认证，避免引入额外安全过滤链。
2. **白名单额外包含 refresh**：任务书字面只列 login/health；但 access 过期后刷新请求不能依赖有效 access，且上游 `design.md` §4.3 明确 `/api/auth/refresh` 白名单。已在报告 §1.3 说明；其余请求仍强制 Bearer。
3. **黑名单 fail closed**：Redis 异常返回 500，不放行；避免已登出 token 因存储故障复活。
4. **统一 HTTP 200 业务体**：401/500 均 HTTP 200，`code` 区分；Swagger 阻断使用 HTTP 404（不是业务 API）。
5. **健康检查不依赖 Redis**：关闭 Redis health indicator，liveness 不被缓存故障拖垮。
6. **身份头防伪**：转发前移除 `X-User-Id`/`X-Username`/`X-User-Perms`，只保留原始 `Authorization`。

## 4. 执行过的命令与真实结果

环境：JDK 17.0.19、Maven 3.9.16；Maven 本地仓库指向工作区 `.m2/repository`。

| 命令 | 结果 |
|---|---|
| `cd gateway && mvn test` | BUILD SUCCESS，20 tests，0 failures/errors |
| `cd gateway && mvn -q -DskipTests package` | exit 0，生成 42 MB 可执行 jar |
| `openspec validate upms-gateway --strict` | valid |
| `openspec status --change upms-gateway` | 4/4 artifacts complete |

端到端（后端 test profile 18080 + 网关默认 7000）：

| 验证 | 结果 |
|---|---|
| 无 token `GET /api/system/user/page` | HTTP 200，`code=401` |
| `POST /api/auth/login` admin/admin123 | `code=200`，access 297 字符，refresh 299 字符 |
| 带 access 请求用户分页 | `code=200`，`total=1` |
| `GET /actuator/health` | HTTP 200，`status=UP` |
| `GET /auth/userinfo` | `code=200`，25 个权限码 |
| 伪造/过期/refresh 冒充 access | `code=401` |
| 无 access 刷新 | `code=200`，refreshToken 不变 |
| CORS 预检 5173 | 200 + `Access-Control-Allow-Origin` |
| 非允许来源 | 403，无 ACAO |
| 6 条 Swagger 路径 | 全部 404 |
| Redis 黑名单 SET 后请求 / DEL 后请求 | 401 / 200 |
| 后端不可达 | HTTP 200，`code=500` 统一 JSON |

## 5. 未完成项与风险

- 本机 8080 被外部进程占用，端到端验证用 18080 + `BACKEND_URI` 覆盖；默认配置仍为 8080。
- 后端 test profile 使用内存 TokenStore，登出黑名单无法与网关 Redis 联动；网关侧黑名单通过手动写 Redis 验证，后端登出链路由 `upms-backend` 单测覆盖。
- 网关不校验用户停用/删除（后端职责）。
- 刷新白名单相对任务书字面有扩展，见报告 §1.3；若严格按字面验收需回退并接受刷新不可用。
- 未 push、未合并 `main`、未创建 PR。

## 6. 交付物

- 工作区根目录：`gateway-report.md`
- OpenSpec：`openspec/changes/upms-gateway/`
