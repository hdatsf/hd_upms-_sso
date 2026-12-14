# frontend-shell Specification

## Purpose
定义 UPMS 管理台的受保护布局、按后端授权菜单生成的侧边导航、面包屑、用户区与页面级异常状态，保证不同角色只看到其被授权的菜单与页面。

## Requirements

### Requirement: 受保护布局与动态菜单

系统 SHALL 在登录后展示受保护布局：可折叠侧边栏、顶部面包屑、右上角用户下拉与内容区。侧边菜单 SHALL 来自 `GET /auth/menus` 返回的授权菜单树，仅渲染 M（目录）与 C（菜单）节点，F（按钮）不生成菜单或路由。

#### Scenario: 按授权渲染菜单
- **WHEN** admin 登录并加载 `/auth/menus`
- **THEN** 侧边栏展示“系统管理”目录及其下 5 个页面菜单
- **AND** 折叠后仅保留图标，悬浮可查看名称

#### Scenario: 无可见子项的目录
- **WHEN** 某个 M 目录下没有任何当前用户可见的 C 菜单
- **THEN** 该目录不渲染，F 节点不渲染

#### Scenario: 菜单加载失败
- **WHEN** `/auth/menus` 返回 500 或网络错误
- **THEN** 内容区展示错误提示与“重试”按钮，保留登录态且不白屏

### Requirement: 面包屑与用户区

系统 SHALL 根据当前路径在授权菜单树中的祖先链生成面包屑；用户区 SHALL 展示当前用户昵称或用户名，并提供退出入口。

#### Scenario: 系统管理页面面包屑
- **WHEN** 用户访问 `/system/role`
- **THEN** 面包屑展示“首页 / 系统管理 / 角色管理”

#### Scenario: 用户信息展示
- **WHEN** 布局加载完成
- **THEN** 右上角展示 `/auth/userinfo` 返回的昵称（缺失时用用户名）

### Requirement: 页面级 403、404 与加载状态

系统 SHALL 区分“已知页面但未授权”与“未知路径”：前者渲染 403 结果页，后者渲染 404 结果页；页面与表格 SHALL 提供加载、空数据与错误状态。

#### Scenario: 未授权已知页面
- **WHEN** 已登录用户直接访问其菜单未授权的 `/system/menu`
- **THEN** 系统展示 403 页面与“返回首页”，不渲染该页面内容

#### Scenario: 未知路径
- **WHEN** 用户访问未登记的 `/unknown/path`
- **THEN** 系统展示 404 页面与“返回首页”

#### Scenario: 列表空数据
- **WHEN** 分页接口返回 `total=0`
- **THEN** 表格展示“暂无数据”空态，分页总数显示 0

### Requirement: 兼容入口路由

系统 SHALL 提供 `/users`、`/roles`、`/departments`、`/permissions` 入口并重定向到对应的 `/system/*` 页面，以兼容外部链接。

#### Scenario: 兼容路由重定向
- **WHEN** 已登录用户访问 `/departments`
- **THEN** 系统重定向到 `/system/dept` 并展示部门管理
