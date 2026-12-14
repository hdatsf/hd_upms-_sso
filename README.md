# UPMS 用户权限管理系统

UPMS 单仓工程：Spring Cloud Gateway 统一入口（7000，同时托管前端页面与 `/api` 接口）
→ Spring Boot 服务端（7001）；前端 React 18 + Umi4 + Ant Design 5 构建产物由网关直接提供。
外部用户只感知网关一个地址 `http://localhost:7000`，MySQL + Redis 使用本地实例。
Umi dev server（8000）仅用于前端热更新开发，不是交付入口。

- 需求工作项：`issue-1797056648162328304`（本地来源）
- 数据库脚本：`sql/schema.sql`、`sql/data.sql`（与 `server/src/main/resources/db/mysql/` 同步）

## 目录

```text
.
├── pom.xml                  # Maven 父工程（聚合 gateway、server）
├── gateway/                 # Spring Cloud Gateway 7000（前端托管 + JWT/黑名单/路由/CORS/Swagger 隔离）
├── server/                  # Spring Boot 3.3.1 服务端 7001（认证 + RBAC + 5 个系统管理模块）
├── web/                     # React 18.3.1 + @umijs/max 4.4.x + AntD 5（构建产物 dist 由网关托管）
├── docs/                    # 架构与接口说明
├── scripts/                 # 本地启动与验证脚本
├── sql/                     # schema.sql / data.sql 留存脚本
├── README.md
├── AGENTS.md
└── .env.example
```

> 逻辑模块名 gateway / backend / frontend 与物理目录 gateway / server / web 的映射见
> `design.md` §1.3（D-02）。

## 端口与环境变量

| 服务 | 默认 | 环境变量 |
|---|---:|---|
| gateway（唯一入口：页面 + API） | 7000 | `GATEWAY_PORT` |
| server | 7001 | `SERVER_PORT` |
| web dev（Umi，仅开发热更新） | 8000 | `PORT` / `WEB_PORT` |
| MySQL | 3306 | `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD` |
| Redis | 6379 | `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`REDIS_DATABASE` |

链路相关变量：

- 网关转发目标：`BACKEND_URI`（默认 `http://127.0.0.1:7001`）。
- 网关托管前端：`UPMS_WEB_ENABLED`（默认 true）、`UPMS_WEB_ROOT`（默认 `web/dist`，
  相对启动目录或 `file:/abs/path`；也支持 `classpath:static/`）。
- 网关 CORS 白名单：`CORS_ALLOWED_ORIGINS`
  （默认 `http://localhost:7000,http://127.0.0.1:7000,http://localhost:8000,http://127.0.0.1:8000`；
  网关同源托管页面时浏览器不触发 CORS，8000 仅用于 Umi dev server）。
- 前端代理目标：`GATEWAY_URL`（默认 `http://127.0.0.1:7000`）；浏览器 API 基址
  `API_BASE_URL`（默认 `/api`，统一入口下与页面同源；不要改成绝对 7001 地址）。
- 其他后端变量：`JWT_SECRET`、`JWT_ACCESS_TTL`（默认 1800）、`JWT_REFRESH_TTL`（默认 86400）、
  `UPMS_DB_AUTO_CREATE`（默认 true）、`UPMS_DB_TYPE`（默认 MYSQL）、`UPMS_TOKEN_STORE`（默认 redis）。

完整清单见根目录 `.env.example`；脚本不会自动加载 `.env`，需要时
`set -a; source .env; set +a` 后再执行命令。

## 环境要求

- JDK 17
- Maven 3.9+
- Node.js 20+、npm 10+（仅前端构建需要）
- 本机 MySQL 8（默认 `127.0.0.1:3306`，`root/123456`，库 `upms`）
- 本机 Redis 6+（默认 `127.0.0.1:6379`，密码 `123456`）
- Docker 非必需，不交付 docker-compose

## 数据库自动初始化

启动 `server` 时：

1. `DataSourceConfig` 在连接池创建前执行
   `CREATE DATABASE IF NOT EXISTS upms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci`；
2. Spring `spring.sql.init` 自动执行 `db/mysql/schema.sql` 与 `db/mysql/data.sql`；
3. 脚本使用 `CREATE TABLE IF NOT EXISTS` / `ON DUPLICATE KEY UPDATE id=id`，重复启动幂等。

8 张表：`sys_user`、`sys_role`、`sys_menu`、`sys_dept`、`sys_permission`、
`sys_user_role`、`sys_role_menu`、`sys_role_permission`。

种子数据：默认部门、`SUPER_ADMIN` 超级管理员角色、`admin/admin123`、1 个 M 目录 +
5 个 C 菜单 + 25 个 F 按钮 + 25 个权限码，以及 admin 的全量角色/菜单/权限绑定。
`admin` 是唯一允许非 6 位数字的内置账号；API 创建用户仍强制 6 位数字。

## 快速启动（统一入口：只用 7000）

```bash
# 1) 构建前端（产物 web/dist，网关直接托管）
cd web
npm ci
npm run build
cd ..

# 2) 服务端（7001，启动时自动建库建表）
cd server
mvn spring-boot:run
cd ..

# 3) 网关（7000：页面 + /api/** 去前缀、/auth/** 原样转发；需与 server 使用相同 JWT_SECRET）
cd gateway
mvn spring-boot:run
```

访问（外部用户只感知这一个地址）：

- 管理台：<http://localhost:7000/login>（默认账号 `admin/admin123`）
- 登录接口：`POST http://localhost:7000/api/auth/login`
- Swagger（仅直连 server；网关不路由 Swagger）：<http://localhost:7001/swagger-ui.html>
- 服务端健康检查：<http://localhost:7001/actuator/health>
- 网关健康检查：<http://localhost:7000/actuator/health>

网关托管前端时，GET 页面与静态资源由网关直接返回 `web/dist`；未命中的页面路径回退
`index.html` 并由前端路由守卫跳转 `/login?redirect=`。`/api/**`、`/auth/**`、Actuator、
`/swagger-ui/**`、`/v3/api-docs/**` 不参与 SPA 回退。

网关 `/api/auth/login`、`/api/auth/refresh`、`/actuator/health` 与 CORS 预检免认证；其余接口
要求 `Authorization: Bearer <accessToken>`，并校验 Redis 黑名单 `login:blacklist:{jti}`。
缺少认证信息时：浏览器地址栏导航（`Accept: text/html`）302 跳转 `/login`，API 调用仍返回
HTTP 200 + `{code:401}`，保持接口契约。
`/swagger-ui/**`、`/v3/api-docs/**` 及带 `/api` 的变体由网关直接 404。

### 可选：前端热更新开发

```bash
cd web && npm run dev        # Umi dev server 8000，/api 代理到 http://127.0.0.1:7000
```

8000 仅用于开发调试，交付与验收统一走 7000。

## 后端接口

服务端控制器路径不带 `/api`，经网关访问时加 `/api`：

| 能力 | 服务端路径 |
|---|---|
| 登录 / 刷新 / 登出 | `POST /auth/login`、`POST /auth/refresh`、`POST /auth/logout` |
| 当前用户 / 菜单 | `GET /auth/userinfo`、`GET /auth/menus` |
| 用户 | `GET /system/user/page`、`GET/POST/PUT/DELETE /system/user/{id}`、启停、重置密码、分配角色 |
| 角色 | `GET /system/role/page`、`GET /system/role/list`、CRUD、启停、分配菜单/权限 |
| 菜单 | `GET /system/menu/tree`、`POST/PUT/DELETE /system/menu` |
| 部门 | `GET /system/dept/tree`、`POST/PUT/DELETE /system/dept` |
| 权限码 | `GET /system/permission/page`、`/list`、`/menu-options`、CRUD |

统一响应 `{code,message,data}`：成功 200，参数/业务校验 400，未认证 401，无权限 403，
服务异常 500；业务响应 HTTP 状态统一 200。分页 `data:{records,total,size,current}`。

## 构建与测试

```bash
# 服务端测试（H2 + 内存 TokenStore，不依赖 MySQL/Redis）
cd server && mvn test

# 服务端打包
cd server && mvn -q -DskipTests package

# 网关（JWT/黑名单/CORS/Swagger 隔离 + 前端托管）
cd gateway && mvn test
cd gateway && mvn -q -DskipTests package

# 前端（Umi4；产物在 web/dist；打包时若已构建会嵌入网关 jar 的 classpath:/static/）
cd web && npm ci && npm run build

# 也可执行
bash scripts/test.sh
```

服务端测试使用 `server/src/test/resources/application-test.yml`：H2 内存库、`UPMS_TOKEN_STORE=memory`、
`UPMS_DB_AUTO_CREATE=false`，不会读写 `upms` 业务库。

前端说明：`npm run typecheck` 先执行 `max setup` 生成 `src/.umi` 类型再 `tsc --noEmit`；
`web/src/.umi*`、`web/dist`、`node_modules` 均为生成物，不提交。
`@umijs/max 4.4.12` 依赖的 `spdy@4` 在 Node 22+ 启动时因 `process.binding('http_parser')` 被移除而报错，
`web/shims/spdy` 与 `package.json#overrides` 仅把 HTTPS dev server 的 `spdy.createServer`
替换为原生 http/https；本项目使用 HTTP/1.1，构建与开发链路不受影响。

## 默认账号

`admin / admin123`（BCrypt cost=10，凭 `SUPER_ADMIN` 角色获得全部菜单与权限码）。
生产环境必须通过 `JWT_SECRET`、`DB_PASSWORD`、`REDIS_PASSWORD` 覆盖本地默认值，并重置默认管理员密码。

## 安全说明

- 仓库只包含本地开发默认值，不含生产凭据。
- 登录失败统一提示「用户名或密码错误」；日志不记录密码/token 全文。
- access 30 分钟、refresh 1 天；refresh 不轮换；同账号多端在线；登出只失效当前端。
- 网关前置校验 access token 与 Redis 黑名单；服务端仍独立二次验签并校验用户状态。
- 网关不转发客户端伪造的 `X-User-Id`、`X-Username`、`X-User-Perms`；Swagger 仅允许直连服务端。
- admin 无硬编码特权：清空其角色绑定后管理接口返回 403。
- 重置密码会删除该账号所有 refreshToken；若重置的是当前登录账号，还会把当前 access 加入黑名单。
- 内置 `SUPER_ADMIN` 角色禁止停用、删除、改编码；当前账号不允许移除自己的全部角色或停用/删除自己。
- 不 push、不合并主分支、不创建 PR。
