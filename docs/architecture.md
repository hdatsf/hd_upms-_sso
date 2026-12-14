# 架构说明

## 1. 模块与端口

```text
Browser (唯一入口 http://localhost:7000)
   │  页面与 /api 同源；未登录页面导航由前端守卫跳 /login，未认证接口导航 302 -> /login
   ▼
gateway :7000  (Spring Cloud Gateway / WebFlux)
   │  0) SpaWebFilter：GET 页面/静态资源返回 web/dist；页面路径回退 index.html
   │  1) CORS（默认 7000/8000）
   │  2) SwaggerBlockFilter：/swagger-ui/**、/v3/api-docs/** 及 /api 变体 -> HTTP 404
   │  3) AuthGlobalFilter：白名单 /api/auth/login、/api/auth/refresh；验 JWT + Redis 黑名单
   │  4) /api/** StripPrefix=1 -> http://127.0.0.1:7001（BACKEND_URI）
   ▼
server :7001  (Spring Boot 3.3.1 MVC + MyBatis-Plus)
   │  JwtAuthenticationFilter（独立二次验签 + 用户状态）
   │  PermissionInterceptor（@RequiresPerm 权限码并集）
   │
   ├── MySQL 127.0.0.1:3306/upms   （启动自动建库/建表 + 幂等种子）
   └── Redis 127.0.0.1:6379        （login:refresh:* / login:blacklist:*）
```

| 模块 | 物理目录 | 职责 | 不该做的事 |
|---|---|---|---|
| 网关 | `gateway/` | 路由、CORS、统一入口、JWT 验签、Redis 黑名单、Swagger 阻断 | 不写业务 CRUD，不直连业务库 |
| 服务端 | `server/` | 认证、RBAC、5 个系统管理模块、统一响应、数据初始化 | 不把鉴权只交给网关；不把 `/api` 写进控制器 |
| 前端 | `web/` | 登录、会话、动态菜单、按钮权限、页面 | 不硬编码用户权限；不直连 7001；不打印 token |

端口可覆盖：`GATEWAY_PORT`、`SERVER_PORT`、`PORT`（Umi dev server）。交付与验收只使用网关 7000；
8000 仅用于前端热更新开发。

## 2. 关键实现

### 2.1 gateway

- `SpaWebFilter`：GET 页面/静态资源读取 `UPMS_WEB_ROOT`（默认 `web/dist`，回退 `classpath:/static/`）；
  未命中的无扩展名路径返回 `index.html`；`/api/**`、`/auth/**`、Actuator、Swagger 路径不参与回退。
- `AuthGlobalFilter`：放行白名单（默认 `/api/auth/login`、`/api/auth/refresh`、`/actuator/health`），
  其余请求校验 `Bearer` access token（签名、`typ=access`、过期）并查
  `login:blacklist:{jti}`；API 调用失败返回 HTTP 200 + `{code:401}`，浏览器地址栏导航失败 302 到
  `/login?redirect=`，Redis 故障返回 `{code:500}`（fail-closed）。
- `SwaggerBlockFilter`：`/swagger-ui/**`、`/v3/api-docs/**`、`/api/swagger-ui/**`、`/api/v3/api-docs/**` 返回 404。
- `CorsConfig`：读取 `CORS_ALLOWED_ORIGINS`（默认 8000），CORS 只在网关处理。
- `GatewayErrorWebExceptionHandler`：把网关异常统一为 `{code,message,data}`。
- 路由：`/api/**`（StripPrefix=1）与 `/auth/**` 均转发 `BACKEND_URI`。

### 2.2 server

- `JwtAuthenticationFilter`：独立验签、查黑名单、校验 `sys_user` 状态与角色，写入 `AuthContext`。
- `PermissionInterceptor` + `@RequiresPerm`：按启用角色权限码并集校验，无权限抛 403。
- 5 个系统管理模块：`system/user|role|menu|dept|permission`，controller/service/mapper/entity 分层。
- `RelationMapper`：`sys_user_role`、`sys_role_menu`、`sys_role_permission` 的替换式授权（恢复旧行或插入）。
- `DataSourceConfig`：连接池创建前建库（utf8mb4）；`spring.sql.init` 执行幂等 `schema.sql`/`data.sql`。
- `GlobalExceptionHandler`：`@Valid` 失败聚合字段错误返回 code=400；业务异常/403/500 统一结构。
- `JacksonConfig`：包装类型 `Long` 序列化为字符串（避免 JS 精度丢失），分页数字字段保持数字。

### 2.3 web

- `@umijs/max 4.4.12`（Umi4，不使用 Vite）；`config/config.ts` 定义路由、`/api` 代理、`API_BASE_URL`。
- `src/app.tsx`：`rootContainer` 注入 AntD `ConfigProvider(zhCN)`、`App` 与 `AuthProvider`。
- `src/wrappers/AuthGuard.tsx`：无 token 跳 `/login?redirect=`；用户信息加载失败展示错误重试。
- `src/layouts/BasicLayout.tsx`：左侧动态菜单（后端 `/auth/menus`）、面包屑、折叠、用户下拉退出。
- `src/pages/system/SystemPage.tsx`：按 `/system/*` 与授权菜单树匹配，`pageMap` 懒加载页面；
  已注册未授权 → 403，未注册 → 404。
- `src/api/http.ts`：Axios 基址 `API_BASE_URL`（默认 `/api`），Bearer 注入，401 单飞刷新，
  刷新失败清 token 跳登录。

## 3. 认证流

1. `POST /api/auth/login`（服务端 `/auth/login`）：BCrypt 校验；签发 access（30 分钟）与 refresh（1 天）；
   refresh 按 `login:refresh:{userId}:{jti}` 存 Redis；返回双 Token。
2. 前端保存 access/refresh 到 localStorage；请求带 `Authorization: Bearer <access>`。
3. 网关验签 + 黑名单，StripPrefix 转发到服务端。
4. 服务端再次验签，按启用角色实时计算权限码；`@RequiresPerm` 返回业务 403。
5. access 过期：前端用 refresh 换发新 access，refresh 不轮换。
6. 登出：当前 access 的 jti 写黑名单（TTL=剩余有效期），按 `sid` 删除当前端 refresh，其他端不受影响。
7. 重置密码：删除该用户全部 refreshToken；重置自己时同时拉黑当前 access。

## 4. 数据与 RBAC

- 8 张表：`sys_user`、`sys_role`、`sys_menu`、`sys_dept`、`sys_permission`、`sys_user_role`、`sys_role_menu`、`sys_role_permission`。
- 全局逻辑删除 `deleted`；`username` 6 位数字、单列唯一、删除后不复用。
- 菜单 `type`：M 目录 / C 菜单 / F 按钮；权限码通过 `sys_permission.menu_id` 归属菜单。
- admin 无硬编码特权：仅通过 `sys_user_role` 绑定超级管理员角色，角色再绑定全部菜单与权限码。
- 用户必须且仅属于一个部门（`dept_id NOT NULL`）；部门树删除需校验子部门与关联用户。
- 删除菜单时同步逻辑删除 `sys_role_menu` 关联，避免角色菜单回显出现已删除 id。
- 内置 `SUPER_ADMIN` 角色禁止停用、删除、改编码；当前账号不能移除自己的全部角色。

## 5. 与上游设计的关系

实现与 `design.md` §1.3 的裁决一致：端口 7000/7001/8000、物理目录 `gateway/server/web`、
前端 `@umijs/max 4.4.x`（不使用 Vite）、不交付 docker-compose。平台通用模板中的
8081/8080/5173、`backend/`、`frontend/`、Vite 均不作为本项目默认值。
