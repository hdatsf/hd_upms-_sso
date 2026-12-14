# Proposal

## Why

脚手架目前只有可启动的空壳，缺少认证、RBAC 与系统管理业务能力，无法支撑 UPMS 的登录、授权和后台管理验收。本变更在既有 `server/` 模块内补齐后端能力，为前端与网关联调提供真实接口。

## What Changes

- 新增 JWT 双 Token 认证：登录、刷新（不轮换 refresh）、登出（access 黑名单 + 当前端 refresh 删除）、当前用户信息与授权菜单树。
- 新增接口级 RBAC：`@RequiresPerm` 注解 + 拦截器，权限码按启用角色实时取并集；admin 不做硬编码特权。
- 新增用户、角色、菜单、部门、权限码的 CRUD、启停、重置密码、分配角色/菜单/权限能力。
- 新增统一响应、分页、参数校验与全局异常处理；业务响应 HTTP 200，业务码区分 400/401/403/500。
- 新增 MySQL 启动自动建库/建表/种子、H2 test profile 自动建表/种子，并留存 `sql/schema.sql`、`sql/data.sql`。
- 新增后端集成测试，覆盖认证、RBAC、核心 CRUD、逻辑删除与分页契约。

## Capabilities

### New Capabilities

- `authentication`: 登录、刷新、登出、当前用户信息、授权菜单与 Token 会话契约。
- `rbac`: 权限码计算、接口级鉴权、菜单/权限并集与 admin 无旁路约束。
- `system-management`: 用户、角色、菜单、部门、权限码的后台管理行为。
- `data-initialization`: MySQL/H2 建表、种子数据、幂等初始化与留存脚本。
- `api-contract`: 统一响应、分页、参数校验、错误码与逻辑删除契约。

### Modified Capabilities

<!-- 无既有 spec，故无修改能力。 -->

## Impact

- 代码：`server/` 的 `common`、`auth`、`system` 包；新增 `db/mysql`、`db/h2` 资源。
- 数据：新增 8 张业务表与种子数据；`sql/` 留存脚本。
- 接口：服务端新增 `/auth/**`、`/system/**`，经网关 `/api/**` 访问；不改 `gateway/`、`web/`。
- 依赖：仅使用父 POM 已锁定的 Spring Boot、MyBatis-Plus、JJWT、H2、springdoc 版本，不新增版本。
- 运行：默认连接本机 MySQL/Redis，全部可通过环境变量覆盖；测试使用 H2 + 内存 TokenStore，不依赖外部服务。
