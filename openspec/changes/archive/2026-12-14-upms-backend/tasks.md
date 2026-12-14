# Tasks

## 1. 公共基础

- [x] 1.1 扩展统一响应与分页 DTO（`Result`、`PageResult`、`PageQuery`、`StatusRequest`），验证 Jackson 契约测试
- [x] 1.2 实现参数校验与全局异常处理（400 聚合、401、403、404、500），验证 MockMvc 错误结构测试
- [x] 1.3 配置 Jackson（Long→字符串、分页 long 保持数字、时间格式、data:null）、MyBatis-Plus 分页、审计填充，验证上下文测试
- [x] 1.4 替换 Spring Security 基线为无状态 + BCrypt，验证无默认 401/HTML 错误页

## 2. 认证与会话

- [x] 2.1 实现 JJWT 0.12.6 双 Token 签发/解析与密钥长度校验，验证登录成功测试
- [x] 2.2 实现 TokenStore（Redis/内存）与登录、刷新、登出流程，验证刷新不轮换、登出黑名单测试
- [x] 2.3 实现 JwtAuthenticationFilter 与 AuthContext，验证无 token、伪造 token 返回 401
- [x] 2.4 实现 userinfo 与当前用户菜单树，验证 admin 返回 25 个权限码、6 个 M/C 菜单

## 3. RBAC 与系统管理

- [x] 3.1 实现 `@RequiresPerm`、`@LoginOnly` 与 PermissionInterceptor，验证无权限 403、有权限 200
- [x] 3.2 实现用户 CRUD、启停、重置密码、分配角色，验证 6 位数字校验、唯一性含删除行、替换式授权
- [x] 3.3 实现角色 CRUD、启停、分配菜单/权限，验证祖先 M 自动补齐、删除已分配角色 400
- [x] 3.4 实现菜单树 CRUD 与层级/环校验，验证 M/C/F 树结构与删除引用约束
- [x] 3.5 实现部门树 CRUD 与同父重名/删除引用约束，验证删除有用户部门 400
- [x] 3.6 实现权限码 CRUD、列表与菜单选项，验证 code 唯一、menuId 必须为 C、删除引用检查

## 4. 数据库与配置

- [x] 4.1 编写 MySQL schema/seed（8 表、索引、种子、幂等），同步 `sql/schema.sql`、`sql/data.sql`
- [x] 4.2 编写 H2 schema/seed 并接入 test profile，验证 `mvn test` 不依赖 MySQL/Redis
- [x] 4.3 实现 MySQL 自动建库 DataSource 引导与环境变量覆盖，验证本机启动初始化

## 5. 测试与构建

- [x] 5.1 编写认证、RBAC、用户/角色/部门/菜单/权限 CRUD 集成测试，验证 `cd backend && mvn test` 通过
- [x] 5.2 执行 `cd backend && mvn -q -DskipTests package`，验证 BUILD SUCCESS
- [x] 5.3 执行本机 MySQL 初始化与接口冒烟（登录、userinfo、分页），记录真实结果

## 6. 交付

- [x] 6.1 更新 `sql/README.md` 与必要的后端说明，核对无 gateway/frontend 改动
- [x] 6.2 运行 `openspec validate upms-backend --strict` 与 `openspec status --change upms-backend`
- [x] 6.3 编写运行工作区 `backend-report.md`，记录接口、表、测试命令真实结果、change id
- [x] 6.4 检查 `git diff`，确认不 push、不合并、不建 PR
