# frontend-auth Specification

## Purpose
定义 UPMS 管理台的登录、会话保持、请求鉴权、401 刷新与路由守卫行为，保证未登录用户无法访问受保护页面、Token 失效后能自动恢复或重新登录。

## Requirements

### Requirement: 登录与令牌保存

系统 SHALL 在登录页提交 6 位数字用户名与密码到 `POST /auth/login`，成功后保存 accessToken 与 refreshToken，并跳转到登录前记录的站内路径或仪表盘。

#### Scenario: 登录成功
- **WHEN** 用户在登录页输入 `admin` / `admin123` 并提交
- **THEN** 系统展示提交中状态、调用登录接口、写入双 Token，并跳转 `/dashboard`
- **AND** 后续请求自动携带 `Authorization: Bearer <accessToken>`

#### Scenario: 登录失败
- **WHEN** 后端返回业务码非 200（如密码错误）
- **THEN** 页面保留输入并展示后端 `message`，不写入任何 Token
- **AND** 登录按钮恢复可点击

#### Scenario: 已登录访问登录页
- **WHEN** 浏览器已存在 accessToken 且用户访问 `/login`
- **THEN** 系统直接跳转 `/dashboard`

### Requirement: 受保护请求与 401 刷新

系统 SHALL 对业务接口统一解析 `{code,message,data}`；仅当 `code=200` 时向页面返回 `data`，其他业务码以错误对象拒绝。收到 401 时 SHALL 使用 refreshToken 换取新 accessToken 并重放原请求，同一时刻并发 401 只发起一次刷新。

#### Scenario: 并发 401 单飞刷新
- **WHEN** 多个请求同时返回 `code=401` 且 refreshToken 有效
- **THEN** 系统只调用一次 `/auth/refresh`，取得新 accessToken 后重放全部待恢复请求
- **AND** refreshToken 保持原值不被覆盖

#### Scenario: 刷新失败
- **WHEN** `/auth/refresh` 返回非 200 或网络失败
- **THEN** 系统清除本地双 Token 并跳转 `/login`，不产生循环刷新

#### Scenario: 无权限与业务错误
- **WHEN** 响应 `code=403`
- **THEN** 系统提示“无操作权限”并拒绝该请求
- **WHEN** 响应 `code=400` 或 `code=500`
- **THEN** 页面或表单展示后端 `message`；500 不清除登录态

### Requirement: 路由守卫与退出

系统 SHALL 在进入受保护路由前校验本地 accessToken；缺失时跳转 `/login` 并记录站内 redirect。退出登录 SHALL 调用 `/auth/logout`，无论成功失败都清除本地 Token 并回到登录页。

#### Scenario: 未登录访问受保护页面
- **WHEN** 未登录用户访问 `/system/user`
- **THEN** 系统跳转 `/login` 并把 `/system/user` 作为 redirect 保存

#### Scenario: 退出登录
- **WHEN** 用户从右上角下拉点击“退出登录”
- **THEN** 系统调用退出接口、清除双 Token、返回 `/login`
- **AND** 再次访问受保护页面仍要求登录

#### Scenario: Token 被服务端判定失效
- **WHEN** accessToken 已过期且 refresh 不可用（如服务端登出黑名单或 refresh 过期）
- **THEN** 受保护请求返回 401，系统清除 Token 并跳转登录页
