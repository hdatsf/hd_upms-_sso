# 后端接口清单

> 服务端控制器路径不带 `/api`；经网关访问时加 `/api`（网关 `StripPrefix=1`）。
> 本文件描述 `upms-backend` 已实现接口，默认服务端 7001；外部统一经网关 7000 访问（页面与 `/api` 同源）。
> Umi dev server 8000 仅用于前端热更新开发。

## 1. 路径与鉴权

- 外部经网关：`http://localhost:7000/api/...` → 后端 `/...`。
- Header：`Authorization: Bearer <accessToken>`。
- 登录/刷新公开；其他接口要求有效 access；`/system/**` 额外要求对应权限码。
- 权限码取当前用户所有**启用**角色的并集；admin 无硬编码特权。

## 2. 统一响应

```json
{ "code": 200, "message": "success", "data": {} }
```

| code | 含义 |
|---|---|
| 200 | 成功 |
| 400 | 参数校验 / 业务校验失败、资源不存在、冲突、引用阻止、自我保护 |
| 401 | 未登录 / token 无效、过期、黑名单、用户删除或禁用 |
| 403 | 已认证但无权限 |
| 500 | 未捕获异常 / DB / Redis 故障 |
| 404 | 仅未映射路径（HTTP 404，非业务响应） |

- 业务响应 HTTP 状态统一 200。
- 分页：入参 `current/size`（`current>=1`、`1<=size<=100`），响应
  `data:{records,total,size,current}`。
- 参数校验失败 `code=400`，message 汇总字段错误，`data=null`。
- ID 以 JSON 字符串返回；时间格式 `yyyy-MM-dd HH:mm:ss`。

## 3. 认证接口

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| POST | `/api/auth/login` | 公开 | 入参 `username/password`；返回 accessToken、refreshToken、tokenType、expiresIn=1800、refreshExpiresIn=86400 |
| POST | `/api/auth/refresh` | 公开（校验 refresh） | 入参 `refreshToken`；只换发 access，refresh 原值返回 |
| POST | `/api/auth/logout` | 登录 | 当前 access jti 入黑名单，删除当前端 refresh |
| GET | `/api/auth/userinfo` | 登录 | 用户资料、启用角色、权限码集合 |
| GET | `/api/auth/menus` | 登录 | 当前用户授权菜单树（M/C/F） |

## 4. 用户

| 方法 | 路径 | 权限码 |
|---|---|---|
| GET | `/api/system/user/page?current=&size=&username=&status=&deptId=` | `system:user:list` |
| GET | `/api/system/user/{id}` | `system:user:list` |
| POST | `/api/system/user` | `system:user:add` |
| PUT | `/api/system/user/{id}` | `system:user:edit` |
| DELETE | `/api/system/user/{id}` | `system:user:remove` |
| PUT | `/api/system/user/{id}/status` | `system:user:status` |
| PUT | `/api/system/user/{id}/password/reset` | `system:user:reset` |
| GET | `/api/system/user/{id}/roles` | `system:user:list` |
| PUT | `/api/system/user/{id}/roles` | `system:user:assign` |

`username` 新增必须 6 位数字且全局唯一（含逻辑删除行）；编辑不可改名；密码默认 `123456`；
删除/禁用自身返回 400。

## 5. 角色

| 方法 | 路径 | 权限码 |
|---|---|---|
| GET | `/api/system/role/page?current=&size=&roleName=&roleCode=&status=` | `system:role:list` |
| GET | `/api/system/role/list` | `system:role:list` |
| POST | `/api/system/role` | `system:role:add` |
| PUT | `/api/system/role/{id}` | `system:role:edit` |
| DELETE | `/api/system/role/{id}` | `system:role:remove` |
| PUT | `/api/system/role/{id}/status` | `system:role:status` |
| GET | `/api/system/role/{id}/menus` | `system:role:list` |
| PUT | `/api/system/role/{id}/menus` | `system:role:assign` |
| GET | `/api/system/role/{id}/permissions` | `system:role:list` |
| PUT | `/api/system/role/{id}/permissions` | `system:role:assign` |

分配菜单仅允许 M/C，服务端自动补齐祖先 M；分配权限码与菜单相互独立；替换式保存。

## 6. 菜单

| 方法 | 路径 | 权限码 |
|---|---|---|
| GET | `/api/system/menu/tree` | `system:menu:list` |
| POST | `/api/system/menu` | `system:menu:add` |
| PUT | `/api/system/menu/{id}` | `system:menu:edit` |
| DELETE | `/api/system/menu/{id}` | `system:menu:remove` |

`menuType` 取 M/C/F；F 的 `perms` 必须存在且 `sys_permission.menu_id` 等于父 C；
删除前检查子节点与权限码引用。

## 7. 部门

| 方法 | 路径 | 权限码 |
|---|---|---|
| GET | `/api/system/dept/tree` | `system:dept:list` |
| POST | `/api/system/dept` | `system:dept:add` |
| PUT | `/api/system/dept/{id}` | `system:dept:edit` |
| DELETE | `/api/system/dept/{id}` | `system:dept:remove` |

同父级下未删除部门不得重名；删除前检查子部门与用户引用。

## 8. 权限码

| 方法 | 路径 | 权限码 |
|---|---|---|
| GET | `/api/system/permission/page?current=&size=&code=&name=&menuId=` | `system:permission:list` |
| GET | `/api/system/permission/list?menuId=` | `system:permission:list` |
| GET | `/api/system/permission/menu-options` | `system:permission:list` |
| POST | `/api/system/permission` | `system:permission:add` |
| PUT | `/api/system/permission/{id}` | `system:permission:edit` |
| DELETE | `/api/system/permission/{id}` | `system:permission:remove` |

`code` 全局唯一（含逻辑删除行），`menuId` 非空时必须为未删除 C 菜单；删除前检查角色绑定与 F 菜单引用。

## 9. 公开探针与文档

| 方法 | 后端路径 | 说明 |
|---|---|---|
| GET | `/health` | 统一结构健康探针 |
| GET | `/actuator/health` | Spring Boot 健康检查 |
| GET | `/swagger-ui.html` | 仅后端直连可用；网关不路由 |
| GET | `/v3/api-docs` | 仅后端直连可用 |

## 10. Token 与会话

- access 30 分钟；refresh 1 天。
- refresh 存 Redis `login:refresh:{userId}:{jti}`，按端区分；不轮换、不延长 TTL。
- 登出当前端：`login:blacklist:{jti}`（TTL=剩余有效期）+ 删除当前端 refresh。
- 支持同账号多端在线；登出只影响当前端。
- 多角色权限码取并集；停用角色立即从并集剔除。
