# Tasks

## 1. OpenSpec 与依赖

- [x] 1.1 创建 `upms-gateway` change 并写齐 proposal、specs、design、tasks，运行 `openspec validate upms-gateway --strict` 通过
- [x] 1.2 在 `gateway/pom.xml` 增加 JJWT 0.12.6、`spring-boot-starter-data-redis` 与 `reactor-test`（test），运行 `mvn -q -DskipTests package` 通过

## 2. 路由与基础配置

- [x] 2.1 配置 8081 端口、`/api/**` 去前缀与 `/auth/**` 原样转发到 `${BACKEND_URI:http://localhost:7001}`，启动后 `/actuator/health` 返回 200
- [x] 2.2 完善 CORS：允许 `http://localhost:8000`，覆盖常用方法与 Authorization 头，curl 预检验证返回 `Access-Control-Allow-Origin`

## 3. JWT 与黑名单

- [x] 3.1 实现 `JwtVerifier`：HS256 验签、`iss=upms`、`typ=access`、`jti`、过期时间，密钥不足 32 字节启动失败；`JwtVerifierTest` 覆盖有效/过期/篡改/refresh/错误 issuer/短密钥
- [x] 3.2 实现 `BlacklistChecker`（Reactive Redis + 内存测试实现），key 为 `login:blacklist:{jti}`；黑名单命中返回 401，Redis 异常返回 500
- [x] 3.3 实现 `AuthGlobalFilter`：白名单（登录/刷新/health）、OPTIONS 放行、Bearer 解析、401 JSON、身份头清洗；`AuthGlobalFilterTest` 覆盖无 token、非法格式、白名单、黑名单、Redis 异常、OPTIONS、伪造头

## 4. 文档隔离与错误体

- [x] 4.1 实现 `SwaggerBlockFilter`，阻断带/不带 `/api` 的 `/swagger-ui/**`、`/v3/api-docs/**`、`/webjars/**`，走网关返回 404
- [x] 4.2 实现 `GatewayResponses` 与下游异常兜底，401/500 均为 `{code,message,data}` 且 HTTP 200，不泄露堆栈或 token

## 5. 构建、运行与验收

- [x] 5.1 运行 `cd gateway && mvn test`，全部测试通过
- [x] 5.2 运行 `cd gateway && mvn -q -DskipTests package`，生成可执行 jar
- [x] 5.3 启动后端 test profile 与网关，真实验证：无 token `/api/system/user/page` → 401；登录后同名请求 → 200；`/actuator/health` → 200；CORS 预检与 Swagger 404
- [x] 5.4 写工作区根目录 `gateway-report.md`，记录路由、过滤器、change id、真实验证命令与结果、已知限制

## 6. 收尾

- [x] 6.1 检查 `git status`/`git diff` 只包含 `gateway/`、`openspec/changes/upms-gateway/` 与 README 网关说明，不 push、不合并、不建 PR
- [x] 6.2 输出 `implementation.md`，记录改动文件、关键决策、命令结果、未完成项与风险
