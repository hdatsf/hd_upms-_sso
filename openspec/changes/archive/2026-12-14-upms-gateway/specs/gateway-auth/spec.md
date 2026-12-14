# Spec Delta

## Purpose

定义 UPMS 网关对进入后端之前的统一认证行为：放行公开入口与健康检查，对其余请求校验 access token、检查吊销黑名单，并以统一 JSON 错误体拒绝非法请求，保证未登录与已登出的 token 无法穿透到业务服务。

## ADDED Requirements

### Requirement: 受保护请求必须携带有效 access token

网关 SHALL 对白名单以外的所有请求校验 `Authorization: Bearer <token>`。token MUST 使用与后端一致的 HS256 密钥验签、`iss` 必须为 `upms`、`typ` 必须为 `access`、`jti` 必须非空且未过期。

#### Scenario: 无 token 访问受保护接口
- **WHEN** 客户端不携带 `Authorization` 请求 `GET /api/system/user/page`
- **THEN** 网关返回 HTTP 200，响应体为 `{"code":401,"message":"未登录或登录已过期","data":null}`，且不转发到后端

#### Scenario: 合法 access token 放行
- **WHEN** 客户端携带后端签发且未过期的 access token 请求 `GET /api/system/user/page`
- **THEN** 网关完成验签与黑名单检查后转发请求，并原样返回后端的 `{code,message,data}` 响应

#### Scenario: 过期、篡改或错误签发者的 token
- **WHEN** 请求携带已过期、签名被篡改、`iss` 非 `upms` 或格式非法的 token
- **THEN** 网关返回 HTTP 200 且响应体 `code=401`，不转发到后端

#### Scenario: refresh token 被当作 access token 使用
- **WHEN** 请求携带 `typ=refresh` 的 token 访问受保护接口
- **THEN** 网关返回 HTTP 200 且响应体 `code=401`

#### Scenario: 非 Bearer 认证头
- **WHEN** 请求头为 `Authorization: Basic xxx`、`Bearer` 后缺少 token 或存在多余空格
- **THEN** 网关返回 HTTP 200 且响应体 `code=401`

### Requirement: 公开入口与健康检查免认证

网关 SHALL 对登录、刷新、健康检查和 CORS 预检直接放行，不要求 access token。

#### Scenario: 登录接口免认证
- **WHEN** 客户端不携带 token 请求 `POST /api/auth/login` 或 `POST /auth/login`
- **THEN** 网关转发到后端登录接口，返回后端的登录结果

#### Scenario: 刷新接口免认证
- **WHEN** 客户端 access token 已过期且只携带 refresh token 请求 `POST /api/auth/refresh` 或 `POST /auth/refresh`
- **THEN** 网关不要求 access token，直接转发到后端刷新接口

#### Scenario: 健康检查免认证
- **WHEN** 客户端不携带 token 请求 `GET /actuator/health`
- **THEN** 网关本地返回健康状态，状态码为 HTTP 200

#### Scenario: CORS 预检免认证
- **WHEN** 浏览器发送 `OPTIONS` 预检请求且不携带 token
- **THEN** 网关直接处理预检，不返回 401

#### Scenario: 白名单路径的尾斜杠变体
- **WHEN** 客户端不携带 token 请求 `/api/auth/login/` 或 `/auth/login/`
- **THEN** 网关不将其视为白名单，按未认证返回 `code=401`

### Requirement: access token 吊销黑名单校验

网关 SHALL 在验签通过后查询 `login:blacklist:{jti}`。命中黑名单的 token MUST 被拒绝；Redis 不可用时 MUST fail closed，不得降级放行。

#### Scenario: 已登出的 access token
- **WHEN** token 签名有效但其 `jti` 已存在于 Redis 黑名单
- **THEN** 网关返回 HTTP 200 且响应体 `code=401`，不转发到后端

#### Scenario: 黑名单存储不可用
- **WHEN** 网关无法连接 Redis 完成黑名单查询
- **THEN** 网关返回 HTTP 200 且响应体 `code=500`、`message=系统繁忙，请稍后重试`，不转发到后端

### Requirement: 网关错误响应统一且不泄露内部信息

网关 SHALL 使用与后端一致的 `{code,message,data}` JSON 结构，认证失败与内部错误均不得包含异常堆栈、token 或 Redis 细节。

#### Scenario: 认证失败响应结构
- **WHEN** 任一鉴权失败条件命中
- **THEN** 响应 `Content-Type` 为 `application/json`，HTTP 状态为 200，`data` 为 `null`，且 body 仅含 `code`、`message`、`data` 三个字段

#### Scenario: 错误响应不记录 token
- **WHEN** 网关写出 401 或 500 响应
- **THEN** 响应体与日志中均不出现完整 access token 或 refresh token

### Requirement: 客户端身份头不可伪造

网关 SHALL 在转发前移除客户端传入的 `X-User-Id`、`X-Username`、`X-User-Perms` 等身份头，防止绕过网关伪造用户身份。

#### Scenario: 伪造身份头被移除
- **WHEN** 已认证请求同时携带 `X-User-Id: 999`、`X-Username: attacker`、`X-User-Perms: *`
- **THEN** 网关转发给后端的请求中不包含这些头

#### Scenario: 透传认证头与请求标识
- **WHEN** 请求通过 JWT 校验并携带合法 `Authorization`
- **THEN** 网关保留原始 `Authorization`，并向下游提供非空的 `X-Request-Id`

## MODIFIED Requirements

<!-- 无 -->

## REMOVED Requirements

<!-- 无 -->
