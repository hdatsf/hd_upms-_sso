# upms-frontend 实现记录

> **修复轮次校正（2026-12-14）**：本文件记录的是当时节点的执行事实。后续全栈缺陷修复轮次按需求与已批准 design §1.3/D-02/D-03 完成校正：
> 默认端口统一为 gateway 7000 / server 7001 / web 8000；物理目录改为 `server/`、`web/`（父 pom 聚合 gateway、server）；
> 前端由 Vite 5 + React Router 6 迁移为 `@umijs/max` 4.4.12（Umi4，不使用 Vite），`web/config/config.ts` 配置 `/api` 代理 7000、
> Axios 基址默认 `/api`；删除 `docker-compose.yml`。历史段落中的 8081/8080/5173、Vite 与 `backend/`、`frontend/` 仅代表当时状态。


## 1. Change

- change id：`upms-frontend`
- 目录：`openspec/changes/upms-frontend/`
- 产物：`proposal.md`、`design.md`、`tasks.md`、`specs/{frontend-auth,frontend-shell,frontend-system-pages}/spec.md`
- `openspec validate upms-frontend --strict` → `Change 'upms-frontend' is valid`
- `openspec status --change upms-frontend` → `Progress: 4/4 artifacts complete`

## 2. 改动文件

### 2.1 新增

```text
frontend/.env.example
web/src/types/{api,auth,system}.ts
web/src/constants/permissions.ts
web/src/utils/{token,error,redirect,format,menu}.ts
web/src/api/{http,auth,user,role,menu,dept,permission}.ts
web/src/auth/{AuthContext.tsx,usePermission.ts}
web/src/components/{PageLoading,ErrorState,StatusTag,DeptTreeSelect}.tsx
web/src/routes/pageMap.ts
web/src/pages/Forbidden.tsx
web/src/pages/system/{SystemPage,User,Role,Menu,Dept,Permission}.tsx
openspec/changes/upms-frontend/**
```

### 2.2 修改

```text
frontend/index.html                       # 管理台描述、内联 favicon
web/config/config.ts                   # 保留 5173 / 0.0.0.0、/api 与 /auth 代理
web/src/main.tsx                     # BrowserRouter v7 future flags
web/src/App.tsx                      # AuthProvider、路由守卫、/system 动态页、403/404、兼容路由
web/src/layouts/ProtectedLayout.tsx  # 动态菜单、面包屑、用户下拉、退出
web/src/pages/Login.tsx              # 真实登录、redirect、loading、错误提示
web/src/pages/Dashboard.tsx          # 欢迎信息、角色/权限概览、快捷入口
web/src/pages/NotFound.tsx           # 404 Result
web/src/styles.css                   # 加载/工具栏/权限分组/快捷入口样式
README.md                                 # 前端状态与启动命令
```

### 2.3 删除

```text
web/src/pages/SystemPlaceholder.tsx  # 占位页由真实页面替换
```

## 3. 关键决策

- **Vite + React Router 6 保留脚手架**：任务书与技能要求 Vite/5173；不迁移设计说明书中的 Umi4/8000。
- **API 路径**：`VITE_API_BASE_URL` 默认 `http://localhost:7000`；认证 `/auth/*`，业务 `/api/system/*`（网关 StripPrefix）。Vite 增加 `/auth` 代理以支持相对 baseURL 调试。
- **ID 类型为 string**：后端 `JacksonConfig` 将 Long 序列化为字符串，前端统一用 `string` 承载 ID，Tree/TreeSelect/表单/提交均不转 number，避免精度与比较错位。
- **401 单飞刷新**：裸 axios 调 `/auth/refresh`，模块级 `refreshPromise` 合并并发；失败清 Token 跳登录；登录/刷新接口自身 401 不重试。
- **菜单驱动路由**：菜单树只渲染 M/C；`pageMap` 白名单映射 `system/user` 等 component；已知路径未授权 → 403，未知 → 404。
- **按钮级权限**：25 个权限码常量 + `usePermission`；按钮条件渲染，行内操作全部无权限时隐藏操作列。
- **表单初始化**：Modal 打开后由 `useEffect` 重置并回填表单，修复 `destroyOnClose/preserve=false` 下首次挂载丢值的问题。
- **菜单父级选项**：`toOptions` 在父类型不匹配时提升匹配后代，修复选择按钮 F 父级时看不到 C 菜单的问题。

## 4. 执行命令与真实结果

### 4.1 安装与构建

```bash
cd frontend
npm ci
# added 161 packages, audited 162 packages in 7s
# 4 vulnerabilities (2 moderate, 2 high)；allow-scripts 提示 esbuild/fsevents 未执行安装脚本

npm run build
# tsc --noEmit 通过
# vite v5.4.21 building for production...
# ✓ 3123 modules transformed.
# ✓ built in 1.91s
# dist/index.html 0.75 kB；主 vendor chunk index-*.js 889.03 kB（gzip 286.63 kB）
# 仅有 chunk > 500 kB 警告，非错误
```

### 4.2 开发服务器

```bash
npm run dev -- --host 0.0.0.0
# VITE v5.4.21 ready
# Local:   http://localhost:8000/
# Network: http://<lan-ip>:5173/
```

### 4.3 浏览器真实操作（Chromium）

验证环境：后端 jar `18080`（默认 8080 被外部进程占用）、网关 jar `8081`（`BACKEND_URI=http://127.0.0.1:18080`）、前端 `5173`。

- `admin/admin123` 登录 → `/dashboard`；侧边栏“仪表盘 + 系统管理（5 个 C 菜单）”；仪表盘显示角色、25 个权限码、31 个菜单节点。
- 用户管理：列表 1 条；新增 `100001/测试用户/默认部门/启用` 成功；分配 `SUPER_ADMIN` 角色成功并回显；无新增/删除权限时按钮不渲染。
- 角色管理：列表 1 条；分配菜单弹窗回显 6 个 M/C 勾选；分配权限弹窗 5 个菜单分组、25 个权限码全部勾选。
- 菜单管理：31 条树形数据；编辑按钮 F（`system:user:add`）时类型为 F、父级显示“用户管理”、权限码回显正确。
- 部门管理：树表加载“默认部门”；删除被后端拒绝（`DELETE /api/system/dept/1` 业务失败），列表不变。
- 权限管理：分页列表、菜单筛选、“所属菜单”回显“权限管理”；编辑弹窗提示修改权限码不会自动同步。
- Token 刷新：将 accessToken 改为非法值后访问 `/system/user`，网络记录 `POST /auth/refresh → 200`，accessToken 被替换，页面正常加载。
- 未登录守卫：清空 localStorage 访问 `/system/user` → `/login?redirect=%2Fsystem%2Fuser`；登录后回到 `/system/user`。
- 退出：用户下拉“退出登录” → `/login`，两个 Token 均被清除。
- 按钮权限：临时用户 `200001` 仅 `system:user:list` + 菜单 101 → 可访问用户页，无“新增用户”、无“操作”列、状态 Switch 全部 disabled。
- 403/404：临时用户 `200002` 无菜单，直接访问 `/system/user` → 403 结果页；未知 `/unknown/path` → 404 结果页。
- 临时用户/角色已通过 API 清理，库中仅保留 `admin` 与 `SUPER_ADMIN`。

### 4.4 控制台

最终访问 `/dashboard` 与 `/system/user` 时浏览器控制台 **0 errors / 0 warnings**（已消除 Card/Modal 废弃属性、favicon 404、React Router future flag 警告）。

## 5. 未完成项与限制

- 未引入前端单元/E2E 测试框架；以上为真实浏览器操作与网络记录证据。
- 仅 `tsc --noEmit + vite build` 作为自动化质量门禁，未配置 ESLint。
- 主 vendor chunk 约 889 kB（gzip 287 kB），构建提示可继续拆分；页面已按路由懒加载。
- 未修改 `gateway/`、`server/`；未 push、未合并 `main`、未创建 PR。
