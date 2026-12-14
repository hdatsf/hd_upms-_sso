# Proposal

## Why

网关当前只有脚手架级路由与 CORS 配置：任何请求都可直达后端，未校验 JWT，也没有统一 401 响应和 Swagger 隔离。需求要求 8081 作为唯一入口，在进入业务服务前完成 access token 验签、吊销黑名单校验与预检放行，否则未登录请求会穿透到后端，登出后的 token 也无法在入口立即失效。

## What Changes

- 在 `gateway/` 增加全局 JWT 校验过滤器：对白名单以外的请求强制 `Authorization: Bearer <accessToken>`，校验 HS256 签名、`iss=upms`、`typ=access`、`jti` 与过期时间。
- 增加 Redis 黑名单校验（`login:blacklist:{jti}`），命中返回 401；Redis 不可用时 fail closed 返回 500，不降级放行。
- 白名单放行 `/auth/login`、`/auth/refresh`、`/api/auth/login`、`/api/auth/refresh` 与 `/actuator/health`；CORS 预检 OPTIONS 直接放行。
- 统一网关错误体 `{code,message,data}`（HTTP 200），401 返回 `未登录或登录已过期`，500 返回 `系统繁忙，请稍后重试`。
- 保持 `/api/**` → 后端并 `StripPrefix=1`，`/auth/**` 原样转发，默认目标 `http://localhost:7001`，网关端口 8081。
- 完善 CORS：允许 `http://localhost:8000`（及 127.0.0.1 变体），覆盖 GET/POST/PUT/DELETE/OPTIONS 与 Authorization 等请求头。
- 增加 Swagger 文档路径阻断（含 `/api` 前缀变体），网关不引入 springdoc，经 8081 无法访问 Swagger。
- 移除客户端伪造的 `X-User-Id`、`X-Username`、`X-User-Perms` 身份头，并透传 `X-Request-Id`。
- 增加网关单元测试与启动验证，交付 `gateway-report.md`。

## Capabilities

### New Capabilities

- `gateway-auth`: 网关入口的 JWT 校验、白名单、Redis 黑名单、统一 401/500 错误体与身份头防伪。
- `gateway-routing`: 网关路由与去前缀转发、CORS、健康检查、Swagger 隔离与端口配置。

### Modified Capabilities

<!-- 无：本次只新增网关能力，不改动已有后端 spec 的需求。 -->

## Impact

- 代码：仅 `gateway/`（`pom.xml`、`application.yml`、新增 `security/`、`filter/`、`support/` 包），不改 `server/`、`web/`。
- 依赖：新增 JJWT 0.12.6、`spring-boot-starter-data-redis`（Reactive Lettuce）、`reactor-test`（test）。
- 接口：外部入口统一为 `http://localhost:7000`；`/api/**` 去前缀，`/auth/**` 直转；Swagger 仅后端直连可用。
- 环境变量：`GATEWAY_PORT`、`BACKEND_URI`、`JWT_SECRET`、`JWT_CLOCK_SKEW`、`REDIS_*`、`UPMS_BLACKLIST_STORE`、`CORS_ALLOWED_ORIGINS`、`UPMS_AUTH_WHITELIST`。
- 运维：网关与后端必须使用相同 `JWT_SECRET`；Redis 黑名单 key 前缀与后端一致；Redis 故障时受保护请求返回 500（fail closed）。
