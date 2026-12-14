# api-contract Specification

## Purpose
定义统一响应、分页、参数校验、错误码与逻辑删除的外部契约，保证前端与网关按固定结构消费。

## Requirements

### Requirement: 统一响应结构

系统 SHALL 对所有业务接口返回 `{code,message,data}`，成功 `code=200`，失败码为 400/401/403/500，HTTP 状态保持 200（未映射路径 404 例外）。

#### Scenario: 参数校验失败
- **WHEN** 同时缺少 username、nickname、deptId 的新增用户请求
- **THEN** `code=400`，message 汇总三个字段错误，`data=null`

#### Scenario: 无权限
- **WHEN** 已登录用户访问未授权接口
- **THEN** HTTP 200、`code=403`、message「无操作权限」

### Requirement: 分页契约

系统 SHALL 接收 `current`、`size` 并返回 `data:{records,total,size,current}`；`current>=1`、`1<=size<=100`，越界返回 400。

#### Scenario: 正常分页
- **WHEN** 请求 `current=2&size=5`
- **THEN** `size=5`、`current=2`、`records` 长度不超过 5、`total` 为总行数

#### Scenario: 页码超出总页数
- **WHEN** 请求超过总页数的 current
- **THEN** `records=[]` 且 `total` 仍为正确总数

### Requirement: 逻辑删除与唯一性

系统 SHALL 使用 `deleted` 逻辑删除，删除数据不出现在查询中；username、roleCode、permissionCode 使用单列唯一索引，删除后不可复用。

#### Scenario: 删除后同名不可重建
- **WHEN** 用户被逻辑删除后再次创建相同 username
- **THEN** 响应 `code=400`，message 为「用户名已存在」

#### Scenario: 关联关系恢复
- **WHEN** 删除用户角色关系后再次授予同一关系
- **THEN** 恢复既有行 `deleted=0`，关联表无重复行与唯一键错误
