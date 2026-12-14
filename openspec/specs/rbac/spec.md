# rbac Specification

## Purpose
定义接口级 RBAC 的权限计算、拒绝语义与管理员无旁路约束，确保菜单与权限码按启用角色实时生效。

## Requirements

### Requirement: 接口按权限码鉴权

系统 SHALL 从当前登录用户的启用角色计算权限码并集，只有包含 `@RequiresPerm` 指定权限码时才放行受保护接口。

#### Scenario: 有权限放行
- **WHEN** 用户通过启用角色获得 `system:user:list` 并请求用户分页
- **THEN** 响应 `code=200`

#### Scenario: 无权限拒绝
- **WHEN** 用户未获得 `system:user:add` 却请求新增用户
- **THEN** 响应 `code=403`，message 为「无操作权限」，且数据库无新增行

#### Scenario: 未登录拒绝
- **WHEN** 未携带有效 accessToken 请求 `/system/user/page`
- **THEN** 响应 `code=401`

### Requirement: 多角色权限取并集

系统 SHALL 对同一用户的多个启用角色权限码去重取并集；停用角色不参与计算。

#### Scenario: 两个角色并集
- **WHEN** 用户同时绑定提供 `system:user:list` 与 `system:role:list` 的两个角色
- **THEN** 两个查询接口均 `code=200`，userinfo 权限码无重复

#### Scenario: 角色停用立即生效
- **WHEN** 用户绑定的角色被停用后重新请求 userinfo
- **THEN** 该角色的菜单与权限码不再出现

### Requirement: 管理员无硬编码特权

系统 SHALL 不使用用户名、角色编码或固定 ID 作为授权旁路；admin 的权限完全来自角色绑定。

#### Scenario: 清空 admin 角色绑定
- **WHEN** 清空 admin 的 `sys_user_role` 后重新登录并请求管理接口
- **THEN** userinfo 权限码为空、菜单树为空、管理接口 `code=403`

#### Scenario: 恢复 admin 角色绑定
- **WHEN** 恢复 admin 的超级管理员角色绑定后重新登录
- **THEN** 权限码恢复为 25 个、菜单恢复为 6 个、管理接口 `code=200`
