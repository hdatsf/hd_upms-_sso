# 数据库脚本

本目录是后端自动初始化的留存副本，内容与
`backend/src/main/resources/db/mysql/` 保持一致：

- `schema.sql`：8 张表（`sys_user`、`sys_role`、`sys_menu`、`sys_dept`、`sys_permission`、`sys_user_role`、`sys_role_menu`、`sys_role_permission`）的幂等 DDL。
- `data.sql`：admin 账号、超级管理员角色、默认部门、1 个 M 目录 + 5 个 C 菜单 + 25 个 F 按钮、25 个权限码及全量绑定的幂等种子。

## 自动初始化

后端启动时由 Spring `spring.sql.init` 执行 classpath 下的 MySQL 脚本；
`DataSourceConfig` 在连接池创建前自动执行
`CREATE DATABASE IF NOT EXISTS upms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci`。
因此正常情况下不需要手工执行本目录脚本。

## 独立验证（可选）

```bash
# 需要 MySQL 客户端；root/123456 为本地默认值
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS upms_manual DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
mysql -uroot -p upms_manual < sql/schema.sql
mysql -uroot -p upms_manual < sql/data.sql
# 再执行一遍验证幂等
mysql -uroot -p upms_manual < sql/schema.sql
mysql -uroot -p upms_manual < sql/data.sql
```

脚本不写死 `USE upms`，便于在独立库验证；重复执行不报错、不重复种子数据。
生产环境必须通过 `DB_*` 环境变量覆盖默认连接，并重置默认管理员密码。
