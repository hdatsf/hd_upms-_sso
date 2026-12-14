# Spec Delta

## Purpose

定义 UPMS 网关作为唯一前端入口时的路由、跨域、健康检查与文档隔离行为：把 `/api/**` 去前缀转发到后端、把 `/auth/**` 原样转发，并确保浏览器从本地前端开发端口可以安全调用网关。

## ADDED Requirements

### Requirement: API 前缀路由去前缀转发

网关 SHALL 将 `/api/**` 转发到后端服务，并移除第一段 `/api`；后端收到的是去掉前缀后的路径。

#### Scenario: 系统接口经网关去前缀
- **WHEN** 客户端请求 `GET http://localhost:7000/api/system/user/page`
- **THEN** 后端收到 `GET /system/user/page`，网关返回后端的原始响应

#### Scenario: 登录接口经网关去前缀
- **WHEN** 客户端请求 `POST http://localhost:7000/api/auth/login`
- **THEN** 后端收到 `POST /auth/login`，登录响应原样返回

### Requirement: 认证前缀路由原样转发

网关 SHALL 将 `/auth/**` 原样转发到后端，不添加也不移除路径段。

#### Scenario: 直连认证路径
- **WHEN** 客户端请求 `GET http://localhost:7000/auth/userinfo`
- **THEN** 后端收到 `GET /auth/userinfo`，并在 token 合法时返回用户信息

#### Scenario: 直连刷新路径
- **WHEN** 客户端请求 `POST http://localhost:7000/auth/refresh`
- **THEN** 后端收到 `POST /auth/refresh`，刷新响应原样返回

### Requirement: 网关默认监听 7000 且后端目标可配置

网关 SHALL 默认监听 7000，默认将请求转发到 `http://localhost:7001`。端口与后端地址 MUST 可通过环境变量覆盖，且不得在代码中硬编码生产地址。

#### Scenario: 默认端口启动
- **WHEN** 未设置 `GATEWAY_PORT` 启动网关
- **THEN** 网关监听 7000，`/actuator/health` 可访问

#### Scenario: 覆盖后端地址
- **WHEN** 以 `BACKEND_URI=http://127.0.0.1:18080` 启动网关
- **THEN** 所有 `/api/**` 与 `/auth/**` 请求转发到该地址，而不是默认的 7001

### Requirement: CORS 允许本地前端开发源

网关 SHALL 允许 `http://localhost:8000` 与 `http://127.0.0.1:8000` 跨域访问，覆盖 GET、POST、PUT、DELETE、OPTIONS 方法以及 Authorization、Content-Type 等请求头，并允许预检缓存 3600 秒。

#### Scenario: 本地前端预检通过
- **WHEN** 浏览器从 `Origin: http://localhost:8000` 发送 `OPTIONS` 预检请求
- **THEN** 响应包含 `Access-Control-Allow-Origin: http://localhost:8000`，且允许所需方法与请求头

#### Scenario: 非允许来源不获得跨域授权
- **WHEN** 浏览器从 `Origin: http://evil.example` 发起跨域请求
- **THEN** 响应不包含允许该来源的 `Access-Control-Allow-Origin`

### Requirement: 健康检查本地可用

网关 SHALL 通过 `/actuator/health` 暴露本地健康状态，健康检查不得要求 JWT，也不得因下游后端不可用而返回 503。

#### Scenario: 网关健康检查
- **WHEN** 客户端请求 `GET http://localhost:7000/actuator/health`
- **THEN** 网关返回 HTTP 200 且 body 中 `status` 为 `UP`

### Requirement: Swagger 文档不得经网关暴露

网关 SHALL 阻断 `/swagger-ui/**`、`/v3/api-docs/**`、`/webjars/**` 及其带 `/api` 前缀的变体，返回 404，且不得把请求转发到后端。Swagger 仅允许直连后端。

#### Scenario: 直接访问网关 Swagger UI
- **WHEN** 客户端请求 `GET http://localhost:7000/swagger-ui.html` 或 `GET /swagger-ui/index.html`
- **THEN** 网关返回 HTTP 404，不透传后端文档页面

#### Scenario: 经 API 前缀绕过
- **WHEN** 客户端请求 `GET http://localhost:7000/api/v3/api-docs` 或 `GET /api/swagger-ui.html`
- **THEN** 网关返回 HTTP 404，不转发到后端 `/v3/api-docs` 或 `/swagger-ui.html`

#### Scenario: 后端直连 Swagger 不受影响
- **WHEN** 客户端直接请求 `GET http://localhost:7001/swagger-ui.html`
- **THEN** 由后端返回文档页面或重定向，网关不参与该请求

### Requirement: 下游不可用返回统一错误体

网关 SHALL 在后端连接失败或超时时返回统一 JSON 错误体，而不是暴露容器默认错误页或堆栈。

#### Scenario: 后端不可达
- **WHEN** 后端进程未启动，客户端请求 `POST /api/auth/login`
- **THEN** 网关返回 `{"code":500,"message":"系统繁忙，请稍后重试","data":null}`，不包含异常堆栈

## MODIFIED Requirements

<!-- 无 -->

## REMOVED Requirements

<!-- 无 -->
