# Tasks

## 1. 基础层

- [x] 1.1 新增 `types/`（统一响应、分页、用户、角色、菜单、部门、权限）与 `constants/permissions.ts`
- [x] 1.2 新增 `utils/token.ts`、`utils/format.ts`、`utils/menu.ts`（菜单拍平、祖先链、可导航节点）
- [x] 1.3 重写 `api/http.ts`：`VITE_API_BASE_URL` 默认 8081、Bearer 注入、业务码解包、401 单飞刷新、403/500 提示
- [x] 1.4 新增 `api/{auth,user,role,menu,dept,permission}.ts`，覆盖后端全部接口

## 2. 认证与布局

- [x] 2.1 新增 `auth/AuthContext.tsx`：加载 userinfo/menus、权限集合、错误与重试、退出
- [x] 2.2 重写 `pages/Login.tsx`：真实登录、校验、loading、失败 message、redirect
- [x] 2.3 重写 `layouts/ProtectedLayout.tsx`：动态菜单、折叠、面包屑、用户下拉、退出、菜单错误重试
- [x] 2.4 新增 `pages/Forbidden.tsx`、`pages/NotFound.tsx`，`routes/pageMap.ts` 与 403/404 判定
- [x] 2.5 路由接入：`/system/*` 守卫、兼容 `/users|/roles|/departments|/permissions` 重定向

## 3. 系统管理页面

- [x] 3.1 用户管理：筛选、分页、新增/编辑、删除、启停、重置密码、分配角色、部门树选择
- [x] 3.2 角色管理：筛选、分页、CRUD、启停、分配菜单树、分配权限码树
- [x] 3.3 菜单管理：树形表格、M/C/F 联动表单、父级选择、删除确认
- [x] 3.4 部门管理：树形表格、根/子部门新增、编辑、删除
- [x] 3.5 权限码管理：筛选、分页、CRUD、所属菜单下拉
- [x] 3.6 按钮级权限：按权限码条件渲染，无行内权限隐藏操作列

## 4. 仪表盘与体验

- [x] 4.1 仪表盘展示欢迎信息、角色与权限概览、快捷入口
- [x] 4.2 统一加载/空/错误状态；表单校验与后端 message 展示；重复提交防护
- [x] 4.3 更新 `styles.css`，保证 1366×768 可用、表格横向滚动

## 5. 验证与交付

- [x] 5.1 `cd frontend && npm ci && npm run build` 通过
- [x] 5.2 `npm run dev -- --host 0.0.0.0` 在 5173 启动并真实访问
- [x] 5.3 `openspec validate upms-frontend --strict` 通过并记录 status
- [x] 5.4 输出 `implementation.md` 与工作区根 `frontend-report.md`
