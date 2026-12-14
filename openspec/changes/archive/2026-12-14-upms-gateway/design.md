# Design

## Context

`gateway/` 目前只有 `CorsConfig`、两条路由和一个上下文启动测试，没有安全过滤器。后端（`server/`）已完成 JWT 双 Token、Redis 黑名单与独立二次验签：access token 使用 HS256、`iss=upms`、`typ=access`、`jti`/`sid` claim，黑名单 key 为 `login:blacklist:{jti}`。本节点任务书与 `AGENTS.md` 将本仓库默认端口固定为 gateway 8081、backend 8080；上游 `design.md` 的 7000/7001 目标可通过环境变量对齐，不在本节点改动。

约束：

- 只改 `gateway/` 与 `openspec/changes/upms-gateway/`，不改 `server/`、`web/`。
- 网关基于 WebFlux，不能引入 `spring-boot-starter-web`、springdoc、MyBatis 或 MySQL。
- `/api/**` 去一段前缀，`/auth/**` 原样转发；后端接口已有 `/system/**`、`/auth/**`。
- 统一响应 HTTP 200 + `{code,message,data}`；认证失败 401，内部/下游故障 500。

## Goals / Non-Goals

**Goals:**

- 在网关完成 access token 验签、类型/签发者/过期时间校验和 Redis 黑名单查询。
- 白名单只覆盖登录、刷新、健康检查与 CORS 预检。
- 401/500 使用与后端一致的 JSON 结构，不泄露 token、堆栈或 Redis 细节。
- 保持路由、CORS、Swagger 隔离与健康检查可用，并能用环境变量覆盖端口与后端地址。
- 通过真实启动 gateway + 后端 test profile 验证 401/200/health，而不是只跑单测。

**Non-Goals:**

- 网关不查 MySQL、不校验用户启停/逻辑删除、不做接口级权限码判断（后端职责）。
- 网关不签发/刷新 token，不实现登录失败锁定与验证码。
- 不在本节点实现前端页面或后端业务；不 push、不合并、不建 PR。

## Decisions

### D1: 使用 `GlobalFilter + Ordered` 而不是 Servlet Filter / Spring Security

网关是 WebFlux 栈，`GlobalFilter` 能直接拿到 `ServerWebExchange`，且在路由转发前执行。用 `AuthGlobalFilter`（order `-200`）与 `SwaggerBlockFilter`（order `-300`）组合，避免引入 `spring-boot-starter-security` 带来的 WebFlux 安全链和默认登录页。CORS 保持 `CorsWebFilter`，OPTIONS 在 Auth 过滤器中再次显式放行，避免预检被误判为未认证。

备选：Spring Security WebFlux + `SecurityWebFilterChain`。其配置更重，且需要额外处理 actuator/白名单的 matcher，收益不足。

### D2: JJWT 0.12.6 新 API，密钥启动即校验

`JwtVerifier` 构造时把 `JWT_SECRET` 按 UTF-8 转字节并用 `Keys.hmacShaKeyFor` 生成密钥；不足 32 字节直接抛 `IllegalStateException`，与后端 fail-fast 行为一致。解析使用 `Jwts.parser().verifyWith(key).requireIssuer("upms").clockSkewSeconds(...).build().parseSignedClaims(token)`，随后显式校验 `typ=access` 与 `jti` 非空。

备选：在网关自行解析 Base64 或信任后端校验。前者容易与后端密钥编码不一致；后者会让过期 token 穿透到后端，违背“统一入口前置认证”。

### D3: 黑名单走 Reactive Redis，失败 fail closed

新增 `BlacklistChecker` 接口，生产实现使用 `ReactiveStringRedisTemplate.hasKey("login:blacklist:" + jti)`，key 前缀与后端 `RedisTokenStore` 保持一致；测试实现使用带过期时间的 `ConcurrentHashMap`。查询异常在过滤器中统一转 500，不降级放行，避免 Redis 故障时被登出 token 重新可用。

备选：只在后端查黑名单。这样登出后 token 仍会到达后端，且网关无法快速拒绝；不符合需求“网关查 Redis 黑名单”。

### D4: 白名单按“外部路径 + 内部路径”匹配

配置默认 `/auth/login,/auth/refresh,/actuator/health`，匹配时同时接受原路径和去掉 `/api` 后的路径，因此 `/api/auth/login` 与 `/auth/login` 都放行。白名单做精确匹配，不做前缀/尾斜杠匹配，防止 `/auth/login/../system/...` 或 `/api/auth/login/` 被误放行。

刷新接口必须放行：access token 过期后刷新请求通常不再携带有效 access token；若强制 Bearer，会把“refresh 换 access”的主流程锁死。该选择与上游 `design.md` §4.3 的白名单一致，并在 `gateway-report.md` 记录。

### D5: 身份头清洗与请求 ID

Auth 过滤器在转发前删除 `X-User-Id`、`X-Username`、`X-User-Perms`，保留原始 `Authorization`；`RequestIdFilter`（`HIGHEST_PRECEDENCE`）在缺少 `X-Request-Id` 时生成 UUID。这样即使客户端伪造身份头，后端也不会误用。

### D6: Swagger 阻断放在路由前

`SwaggerBlockFilter` 同时匹配带/不带 `/api` 的 10 类文档路径，命中直接写 404，避免 `/api/swagger-ui.html` 被 `/api/**` 路由 StripPrefix 后转发到后端文档页。网关不引入 springdoc，`/v3/api-docs` 不会由网关自身生成。

### D7: 错误响应由 `GatewayResponses` 统一写出

使用 `ObjectMapper` 序列化 `{code,message,data}`，设置 `application/json;charset=UTF-8`，先检查 `response.isCommitted()` 再写，避免重复提交。认证错误 HTTP 200；Swagger 阻断 HTTP 404；下游不可达由 `ErrorWebExceptionHandler` 兜底为 500 统一 JSON。不把异常 message 拼入响应。

### D8: 测试策略

- `JwtVerifierTest`：有效 access、过期、篡改、refresh 当 access、错误 issuer、短 secret。
- `AuthGlobalFilterTest`：无 token、非法格式、白名单、黑名单命中、Redis 异常、OPTIONS、伪造头移除、合法 token 放行。
- `GatewayApplicationTests`：Spring 上下文加载，使用内存黑名单，避免测试依赖 Redis。
- 真实链路：后端 `test` profile（H2 + 内存 TokenStore）启动在可用端口，网关用相同 `JWT_SECRET` 启动，curl 验证 401/200/health、CORS 预检与 Swagger 404。

## Risks / Trade-offs

- [网关与后端 JWT_SECRET 不一致导致全部 401] → 默认值保持一致；启动命令显式传同一 `JWT_SECRET`；报告写明。
- [Redis 故障导致所有受保护请求 500] → 这是 fail closed 的有意取舍；健康检查关闭 Redis indicator，避免 liveness 被 Redis 拖垮。
- [后端 test profile 使用内存 TokenStore，登出黑名单不写 Redis，网关黑名单无法联动] → 本节点验收只覆盖 401/200/health；登出链路已由后端单测覆盖。生产使用 Redis 时两端共享 key。报告列为限制。
- [8080 被其他进程占用] → 验证时用 `BACKEND_URI` 覆盖到空闲端口，不 kill 非本任务进程；默认配置仍为 8080。
- [网关只校验 token 本身，不校验用户是否停用] → 与设计一致，由后端二次校验兜底；不视为网关缺陷。
- [白名单包含 refresh 与任务书“其余校验 Bearer”的字面差异] → 以 refresh 主流程可用与上游设计 §4.3 为准，报告中显式说明。

## Migration Plan

1. 部署时配置与后端一致的 `JWT_SECRET`、`REDIS_*`，并按需设置 `BACKEND_URI`、`GATEWAY_PORT`、`CORS_ALLOWED_ORIGINS`。
2. 先启动后端并确认 `/actuator/health` 与登录可用，再启动网关。
3. 回滚：停止网关并回退 `gateway/` 变更即可；无数据库迁移，后端与前端不受影响。

## Open Questions

无阻塞问题。生产是否关闭 actuator 的 `info`、是否将网关纳入统一日志/追踪，属于后续运维增强，不影响本次规格与实现。
