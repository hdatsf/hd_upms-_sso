# data-initialization Specification

## Purpose
定义 MySQL/H2 数据库结构、种子数据、幂等初始化与留存脚本的交付契约。

## Requirements

### Requirement: 自动初始化 8 张表与种子

系统 SHALL 在启动时自动创建 `sys_user`、`sys_role`、`sys_menu`、`sys_dept`、`sys_permission`、`sys_user_role`、`sys_role_menu`、`sys_role_permission` 八张表，并写入默认部门、超级管理员角色、admin 用户、1 M + 5 C + 25 F 菜单、25 个权限码与全量绑定。

#### Scenario: 空库首次启动
- **WHEN** 目标 MySQL 库不存在且使用默认配置启动
- **THEN** 自动创建 utf8mb4 库与 8 张表，并写入完整种子数据

#### Scenario: H2 测试初始化
- **WHEN** 使用 test profile 启动测试上下文
- **THEN** H2 自动建表并初始化 admin/admin123，不依赖外部 MySQL/Redis

### Requirement: 初始化可重复执行

系统 SHALL 保证 schema 与 seed 在重复执行或重复启动时幂等，不报错、不重复种子数据。

#### Scenario: 连续启动两次
- **WHEN** 服务停止后再次启动
- **THEN** 启动成功，表数据行数与首次一致

#### Scenario: 留存脚本重复执行
- **WHEN** 在空库连续执行 `sql/schema.sql` 与 `sql/data.sql` 两次
- **THEN** 两次均成功，结构与种子数据一致且无重复行

### Requirement: 连接配置可环境变量覆盖

系统 SHALL 使用环境变量覆盖 MySQL、Redis 与 JWT 配置，代码与脚本不得出现第二套硬编码连接。

#### Scenario: 覆盖数据库地址
- **WHEN** 设置 `DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD` 后启动
- **THEN** 服务连接环境变量指定实例并完成初始化与登录
