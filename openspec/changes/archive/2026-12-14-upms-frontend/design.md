# Design

> **修复轮次校正（2026-12-14）**：本文件记录的是当时节点的执行事实。后续全栈缺陷修复轮次按需求与已批准 design §1.3/D-02/D-03 完成校正：
> 默认端口统一为 gateway 7000 / server 7001 / web 8000；物理目录改为 `server/`、`web/`（父 pom 聚合 gateway、server）；
> 前端由 Vite 5 + React Router 6 迁移为 `@umijs/max` 4.4.12（Umi4，不使用 Vite），`web/config/config.ts` 配置 `/api` 代理 7000、
> Axios 基址默认 `/api`；删除 `docker-compose.yml`。历史段落中的 8081/8080/5173、Vite 与 `backend/`、`frontend/` 仅代表当时状态。


## Context

- 上游已交付：网关 `8081`（`/api/**` StripPrefix 转发、`/auth/**` 透传、CORS 允许 `http://localhost:8000`）、后端 `8080`（统一 `{code,message,data}`、分页 `{records,total,size,current}`）。
- `web/` 是已锁定的 React 18.3.1 + Vite 5 + TypeScript + Ant Design 5 + React Router 6 + Axios 脚手架，`npm ci` 可离线安装。
- 本节点约束：API 基地址 `VITE_API_BASE_URL`，默认 `http://localhost:7000`；开发端口 5173；不改网关/后端。
- 设计说明书 §10 的 Umi 方案与本节点任务书的 Vite 方案冲突，以任务书与 `upms-frontend-admin` 技能为准：保留 Vite，不引入 Umi。

## Goals / Non-Goals

**Goals:**

- 真实对接登录、刷新、登出、用户信息与授权菜单。
- 后端授权菜单驱动侧边栏；页面级 403/404；按钮级权限显隐。
- 五个系统管理页完成列表、分页、筛选、表单校验、CRUD、角色分配菜单/权限。
- 构建与开发服务器可复现：`npm ci && npm run build`、`npm run dev -- --host 0.0.0.0`。

**Non-Goals:**

- 不实现仪表盘业务统计接口（仅欢迎信息与权限概览）。
- 不做数据权限、国际化多语言、主题切换、单元测试框架引入。
- 不新增运行时依赖；不引入状态管理库，使用 React Context + hooks。

## Decisions

### D-01 保留 Vite，路由用 React Router 6

任务书要求 Vite 5 + React Router 6，且脚手架已锁定依赖。相比迁移 Umi：避免重装依赖、避免 `@umijs/max` 与 AntD 5 的额外集成成本，保持 `npm ci` 可复现。

### D-02 API 基地址与路径约定

`VITE_API_BASE_URL` 默认 `http://localhost:7000`。认证接口走 `/auth/*`（网关透传）；业务接口走 `/api/system/*`（网关 StripPrefix 后到后端 `/system/*`）。Vite `server.proxy` 仍保留 `/api` → 8081，便于将 `VITE_API_BASE_URL` 配成空/相对路径时同源调试。

替代方案：统一 `/api` 前缀并让网关转发 `/api/auth/**`——网关当前只透传 `/auth/**`，修改网关超出本节点范围，故不采用。

### D-03 会话模型：localStorage + Context

accessToken/refreshToken 存 localStorage（键 `upms_access_token`、`upms_refresh_token`）。应用级 `AuthProvider` 负责加载 `/auth/userinfo` 与 `/auth/menus`，向布局与页面提供 `user`、`menus`、`permissions`、`menusError`、`reload`。

- 只有明确 401/刷新失败才清 Token；500/网络错误保留登录态并暴露错误与重试。
- 菜单加载失败不把页面误判为 403：403 判断仅在菜单成功加载后执行。

### D-04 401 单飞刷新

Axios 响应拦截器解析业务码：200 解包；401 时使用裸 axios 调 `/auth/refresh`，模块级 `refreshPromise` 保证并发只刷新一次，成功后更新 access 并重放（`_retry` 防循环），失败清 Token 跳登录。登录/刷新/登出请求自身 401 不重试。

### D-05 动态菜单与路由归属

后端菜单 C 的 `path` 即路由（`/system/user` 等），`component` 为 `system/user` 形式。前端 `pageMap` 显式登记 5 个懒加载页面；未知 component → 404。兼容入口 `/users`、`/roles`、`/departments`、`/permissions` 重定向到 `/system/*`，满足技能约定且不破坏后端菜单路径。

### D-06 页面数据加载

每页自行管理：筛选表单、`current/size`、`loading`、`error`；请求失败展示 `Alert` + 重试；空数据由 AntD Table `locale.emptyText` 展示“暂无数据”。所有写操作使用 `confirmLoading`/按钮 loading 防重复提交。

### D-07 权限码常量与渲染

`constants/permissions.ts` 汇总 25 个权限码；`usePermission()` 返回 `hasPerm/hasAny`。按钮采用条件渲染而非 disabled；行内操作全部无权限时整列隐藏。后端 403 仍是最终边界。

### D-08 文件组织

```text
web/src/
├── api/{http,auth,user,role,menu,dept,permission}.ts
├── auth/{AuthContext.tsx,usePermission.ts}
├── components/{PageLoading,ErrorState,DeptTreeSelect,StatusTag}.tsx
├── constants/{permissions,menu}.ts
├── layouts/ProtectedLayout.tsx
├── pages/{Login,Dashboard,Forbidden,NotFound}.tsx
├── pages/system/{User,Role,Menu,Dept,Permission}.tsx
├── routes/pageMap.ts
├── types/{api,auth,system}.ts
└── utils/{token,format,menu}.ts
```

### D-09 表单校验与后端一致

username `^[0-9]{6}$`；password 6–64；nickname ≤50；deptId 必填；roleCode `[A-Za-z0-9_:-]{1,50}`；deptName ≤50；permission code 无空白 ≤100；菜单按 M/C/F 联动必填。后端 message 直接 `message.error` 或表单错误展示，提交失败保留输入。

## Risks / Trade-offs

- [localStorage 存 refreshToken 有 XSS 暴露面] → React 默认转义、无 `dangerouslySetInnerHTML`、无第三方脚本；README 说明风险。
- [前端按菜单 `path` 渲染，后端新增未知 component] → 降级 404 并保留 `pageMap` 白名单，不执行任意路径。
- [业务接口依赖网关 7000] → `.env.example` 与报告写明；直连后端需自行调整 baseURL 与路径前缀。
- [单飞刷新失败会清空登录态] → 仅 401/刷新失败清除；500/网络错误保留 Token 与重试入口。
- [无前端自动化测试框架] → 以 `tsc --noEmit` + `vite build` + 真实浏览器/接口冒烟作为验证证据，报告中如实说明。
