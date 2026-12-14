# authentication Specification

## Purpose
定义 UPMS 后端登录、Token 会话、刷新、登出与当前用户信息的外部行为，供网关与前端按统一契约联调。

## Requirements

### Requirement: 登录签发双 Token

系统 SHALL 在用户名与密码正确、账号启用且未删除时签发 accessToken 与 refreshToken，并将 refreshToken 按端保存。

#### Scenario: 默认管理员登录成功
- **WHEN** 客户端提交 `admin/admin123`
- **THEN** 响应 `code=200`，`data` 包含 `accessToken`、`refreshToken`、`tokenType=Bearer`、`expiresIn=1800`、`refreshExpiresIn=86400`

#### Scenario: 密码错误不泄露账号存在性
- **WHEN** 客户端用错误密码或不存在的用户名登录
- **THEN** 响应 `code=400`，message 为「用户名或密码错误」，不签发 Token

#### Scenario: 禁用账号拒绝登录
- **WHEN** 已禁用账号使用正确密码登录
- **THEN** 响应 `code=400`，message 明确提示账号已禁用

### Requirement: 刷新不轮换 refreshToken

系统 SHALL 仅用有效 refreshToken 换发新 accessToken，refreshToken 原值保持不变且 Redis 记录与 TTL 不修改。

#### Scenario: 重复刷新
- **WHEN** 同一 refreshToken 连续调用刷新接口
- **THEN** 每次 `code=200`，返回新 accessToken 且 refreshToken 与请求值一致

#### Scenario: refresh 失效
- **WHEN** refreshToken 过期、签名错误或服务端记录不存在
- **THEN** 响应 `code=401`，不签发新 accessToken

### Requirement: 登出仅失效当前端

系统 SHALL 将当前 accessToken 的 jti 写入黑名单并把剩余 TTL 作为黑名单 TTL，同时只删除当前端 sid 对应的 refreshToken。

#### Scenario: 登出后当前 access 失效
- **WHEN** 已登录客户端调用登出，再用同一 accessToken 访问受保护接口
- **THEN** 登出 `code=200`；后续请求 `code=401`

#### Scenario: 其他端保持在线
- **WHEN** 同一账号在两个端登录，仅一个端登出
- **THEN** 另一端 access 与 refresh 仍可正常使用

### Requirement: 当前用户信息与授权菜单

系统 SHALL 返回当前用户资料、启用角色、权限码并集与授权菜单树；菜单树包含 M/C/F 且 F 按权限码过滤。

#### Scenario: 查询当前用户
- **WHEN** 携带有效 accessToken 请求 `/auth/userinfo`
- **THEN** 响应包含 id、username、nickname、deptId、deptName、status、roles 与 permissions，不包含密码

#### Scenario: 未携带 Token
- **WHEN** 未携带 Token 请求 `/auth/userinfo`
- **THEN** 响应 `code=401`，message 为「未登录或登录已过期」
