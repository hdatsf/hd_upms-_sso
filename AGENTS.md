# AGENTS.md

本文件是仓库内 AI/人类协作者的执行约束。工程已按需求与已批准设计实现：网关 + 服务端 + Umi 前端，端口 7000/7001/8000。外部唯一入口是网关 7000（同时托管前端构建产物与 `/api` 接口）；Umi dev server 8000 仅用于开发热更新。

## 固定技术栈与版本

- JDK 17；Maven 3.9+
- Spring Boot **3.3.1**
- Spring Cloud **2023.0.3**（Spring Cloud Gateway 4.1.x）
- MyBatis-Plus **3.5.7**（`mybatis-plus-spring-boot3-starter`）
- JJWT **0.12.6**（新 API）
- MySQL Connector/J **8.4.0**
- springdoc-openapi **2.6.0**（仅 backend 启用）
- 前端：React **18.3.1**、`@umijs/max` **4.4.x**（Umi4，不使用 Vite）、TypeScript、Ant Design **5**、Axios

物理目录与版本以需求与 `design.md` D-02/D-03 为准：`gateway/`、`server/`、`web/`。改动版本前先核对 `design.md`。

## 端口与路由

| 服务 | 默认 | 覆盖变量 | 说明 |
|---|---|---|---|
| gateway | 7000 | `GATEWAY_PORT` | 唯一入口：前端页面 + 业务 API |
| server | 7001 | `SERVER_PORT` | 业务 API |
| web | 8000 | `PORT` / `WEB_PORT` | Umi dev server（仅开发） |

- 网关托管前端：GET 页面/静态资源返回 `UPMS_WEB_ROOT`（默认 `web/dist`），页面路径回退 `index.html`；未认证的浏览器导航 302 到 `/login`。
- 网关 `/api/**` → `http://127.0.0.1:7001`（`BACKEND_URI`），`StripPrefix=1`；`/auth/**` 原样转发。
- 前端 `/api` 代理目标用 `GATEWAY_URL` 覆盖（默认 `http://127.0.0.1:7000`）；浏览器 API 基址用 `API_BASE_URL`（默认 `/api`）。
- 网关 CORS 白名单用 `CORS_ALLOWED_ORIGINS`（默认 7000/8000）。
- 网关不透传 `/swagger-ui/**`、`/v3/api-docs/**`；Swagger 只允许直连后端。
- 环境变量完整清单见根目录 `.env.example`。

## 目录职责

- `gateway/`：路由、CORS、后续 JWT 校验 / Redis 黑名单 / Swagger 阻断。不得写业务 CRUD。
- `server/`：`controller/service/mapper/entity` 分层；统一响应、异常处理、RBAC、MyBatis-Plus、自动建库脚本。不得绕过鉴权暴露业务接口。
- `web/`：Umi4 工程（`config/config.ts`、`src/layouts`、`src/pages`、`src/wrappers`）；登录、会话、动态菜单、页面与按钮权限；不得把权限判断只放在前端，也不得打印 token 到 console。
- `docs/`：架构、接口、启动与验收说明。
- `scripts/`：可重复执行的开发/验证脚本，不允许伪造测试结果。
- `sql/`：后续数据库脚本留存目录。

## 命令

```bash
# 单模块构建
cd gateway && mvn -q -DskipTests package
cd server && mvn -q -DskipTests package

# 服务端 H2 测试（不依赖 MySQL/Redis）
cd server && mvn -q test

# 前端（Umi4）
cd web && npm ci && npm run build

# 全量验证
bash scripts/test.sh
```

## 约束

1. **不泄露凭据**：不提交生产密钥、真实密码、token；本地默认值必须可用环境变量覆盖。
2. **不伪造证据**：报告只写真实执行过的命令和结果；失败就记录失败与限制。
3. **不越界**：不扩大需求范围；不 push、不合并主分支、不创建 PR。
4. **数据库脚本幂等**：后续 `sql/schema.sql`、`sql/data.sql` 必须可重复执行；Flyway 迁移一旦应用不得修改历史版本。
5. **用户名规则**：后续实现中 `username` 为 6 位数字、单列全局唯一，逻辑删除后也不可复用。
6. **逻辑删除**：统一 `deleted` 字段；查询默认过滤，删除不物理清除。
7. **响应契约**：HTTP 200 + `{code,message,data}`；成功 200，参数错误 400，未认证 401，无权限 403，服务异常 500。
8. **认证**：JWT 双 Token；access 30 分钟、refresh 1 天；refresh 不轮换、支持多端；登出只失效当前端。
9. **权限**：admin 无硬编码特权；权限码取多角色并集；接口级 `@RequiresPerm` + 前端按钮级控制。
10. **构建产物**：`target/`、`node_modules/`、`dist/` 不提交。
