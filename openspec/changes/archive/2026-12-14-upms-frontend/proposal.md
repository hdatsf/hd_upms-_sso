# Proposal

## Why

`web/` 目前只是可启动的脚手架：登录页写入占位 token、系统管理页是静态占位、菜单是写死的，无法完成登录、鉴权与后台管理验收。本变更把前端补齐为可用的 Ant Design 管理台，直接对接网关（默认 `http://localhost:7000`）暴露的认证与系统管理接口。

## What Changes

- 新增真实登录：`POST /auth/login`，双 Token 写入 localStorage，失败展示后端 message，提交中禁用重复提交。
- 新增请求层：Axios `VITE_API_BASE_URL`（默认 `http://localhost:7000`），请求拦截注入 Bearer；业务码 200 解包、401 单飞刷新（裸 axios 调 `/auth/refresh`）后重放，刷新失败清 token 跳登录；403/500 统一错误提示。
- 新增受保护布局：左侧后端授权菜单树（M/C，F 不渲染）动态生成、折叠、面包屑、右上角用户下拉与退出；菜单加载失败展示错误与重试。
- 新增路由守卫与鉴权路由：未登录跳 `/login` 并记 redirect；已登录访问 `/login` 回仪表盘；已知但未授权页面 403，未知路径 404。
- 新增系统管理页面：用户（分页/搜索/部门筛选/新增/编辑/删除/启停/重置密码/分配角色）、角色（分页/搜索/CRUD/启停/分配菜单/分配权限）、菜单（树表 CRUD，M/C/F 联动）、部门（树表 CRUD）、权限码（分页/搜索/CRUD/所属菜单）。
- 新增按钮级权限：按 `/auth/userinfo` 返回权限码决定按钮显隐，无权限不渲染；无行内操作时隐藏操作列。
- 新增加载/空/错误状态与表单校验（username 6 位数字、密码 6–64、roleCode 格式、必填项等），与后端约束一致。
- 保留 `/users`、`/roles`、`/departments`、`/permissions` 兼容入口，重定向到后端菜单实际路径 `/system/*`。

## Capabilities

### New Capabilities

- `frontend-auth`: 登录页、Token 存储、请求拦截、401 单飞刷新、路由守卫与退出登录。
- `frontend-shell`: 受保护布局、动态菜单、面包屑、403/404 与全局错误/加载状态。
- `frontend-system-pages`: 用户、角色、菜单、部门、权限码五个管理页的列表、表单、弹窗、分页与按钮级权限。

### Modified Capabilities

<!-- 前端此前无 spec，故无修改能力。 -->

## Impact

- 代码：仅 `web/`；不修改 `gateway/`、`server/`。
- 接口：消费 `/auth/login|refresh|logout|userinfo|menus` 与 `/api/system/**`（经网关 `8081`）。
- 依赖：沿用脚手架已锁定的 React 18.3.1、Vite 5、Ant Design 5、React Router 6、Axios，不新增依赖。
- 构建：`npm ci && npm run build`；`npm run dev -- --host 0.0.0.0` 监听 5173。
- 配置：新增 `frontend/.env.example` 说明 `VITE_API_BASE_URL`；不提交真实凭据。
