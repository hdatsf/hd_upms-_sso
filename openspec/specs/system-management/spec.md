# system-management Specification

## Purpose
定义用户、角色、菜单、部门、权限码五个后台管理模块的 CRUD、启停、分配与删除引用约束。

## Requirements

### Requirement: 用户管理

系统 SHALL 提供用户分页、详情、新增、编辑、删除、启停、重置密码与分配角色接口；用户名新增必须为 6 位数字且全局唯一（含已删除行），创建后不可修改。

#### Scenario: 新增用户
- **WHEN** 管理员提交 6 位数字 username、昵称与有效 deptId
- **THEN** 响应 `code=200`，密码以 BCrypt 存储且不出现在响应中

#### Scenario: 用户名非法或重复
- **WHEN** 提交非 6 位数字 username 或已存在（含已删除）username
- **THEN** 响应 `code=400`，message 指明「用户名必须为6位数字」或「用户名已存在」

#### Scenario: 分配角色为替换式
- **WHEN** 用户原有角色 [R1,R2]，管理员提交 [R2]
- **THEN** 回显仅 R2，关联表无重复行

#### Scenario: 删除自身被拒绝
- **WHEN** 当前登录用户删除或禁用自身
- **THEN** 响应 `code=400`，message 为「不能操作当前登录账号」

### Requirement: 角色管理

系统 SHALL 提供角色分页、下拉、CRUD、启停、分配菜单与分配权限码；分配为替换式，菜单仅允许 M/C 且自动补齐祖先 M。

#### Scenario: 分配子菜单自动补父级
- **WHEN** 角色只勾选 C 菜单「用户管理」
- **THEN** 回显同时包含该 C 与其父 M

#### Scenario: 删除已分配角色被拒绝
- **WHEN** 角色仍绑定未删除用户时被删除
- **THEN** 响应 `code=400`，message 为「该角色已分配给用户，无法删除」

### Requirement: 菜单树管理

系统 SHALL 提供全量菜单树与 M/C/F 增删改；父级层级、路径、组件与 F 的权限码归属必须校验。

#### Scenario: 菜单树完整
- **WHEN** 查询 `/system/menu/tree`
- **THEN** 返回 1 个 M、5 个 C 与 25 个 F，层级与 sort 正确

#### Scenario: 删除含子节点菜单被拒绝
- **WHEN** 菜单仍存在未删除子节点时被删除
- **THEN** 响应 `code=400`，message 为「存在子节点，无法删除」

### Requirement: 部门树管理

系统 SHALL 提供部门树与增删改；同一父级下未删除部门不得重名，删除存在子部门或用户的部门必须拒绝。

#### Scenario: 删除有用户的部门被拒绝
- **WHEN** 部门下存在未删除用户时被删除
- **THEN** 响应 `code=400`，message 为「部门下存在用户，无法删除」

### Requirement: 权限码管理

系统 SHALL 提供权限码分页、列表、菜单选项、CRUD；code 全局唯一且可指定所属 C 菜单，删除前检查角色绑定与 F 菜单引用。

#### Scenario: 删除已绑定权限码被拒绝
- **WHEN** 权限码仍被未删除角色绑定
- **THEN** 响应 `code=400`，message 为「该权限码已绑定角色，无法删除」

#### Scenario: 删除无引用权限码
- **WHEN** 权限码无角色绑定且无 F 菜单引用
- **THEN** 逻辑删除成功，列表与角色分配选项均不再出现
