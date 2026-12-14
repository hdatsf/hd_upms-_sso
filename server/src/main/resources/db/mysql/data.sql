-- ============================================================
-- UPMS seed V1 (MySQL 8.0)
-- 幂等：显式 ID + ON DUPLICATE KEY UPDATE id=id（已存在则不覆盖人工改动）
-- 默认账号 admin/admin123（BCrypt cost=10），仅用于本地开发。
-- ============================================================

INSERT INTO sys_dept (id, parent_id, dept_name, sort, deleted, create_by, update_by)
VALUES (1, 0, '默认部门', 1, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_role (id, role_name, role_code, status, remark, deleted, create_by, update_by)
VALUES (1, '超级管理员', 'SUPER_ADMIN', 1, '内置超级管理员角色', 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_user (id, username, password, nickname, dept_id, status, deleted, create_by, update_by)
VALUES (1, 'admin', '$2a$10$dmDMp1Ao.ynKyB/ISo9L6eEYbJZ9mk7uPyr01woFZICvYYNeInzcq',
        '超级管理员', 1, 1, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, sort, deleted, create_by, update_by)
VALUES
  (1, 0, '系统管理', 'M', '/system', NULL, NULL, 'setting', 1, 0, 0, 0),
  (101, 1, '用户管理', 'C', '/system/user', 'system/user', NULL, 'user', 1, 0, 0, 0),
  (102, 1, '角色管理', 'C', '/system/role', 'system/role', NULL, 'team', 2, 0, 0, 0),
  (103, 1, '菜单管理', 'C', '/system/menu', 'system/menu', NULL, 'menu', 3, 0, 0, 0),
  (104, 1, '部门管理', 'C', '/system/dept', 'system/dept', NULL, 'apartment', 4, 0, 0, 0),
  (105, 1, '权限管理', 'C', '/system/permission', 'system/permission', NULL, 'safety-certificate', 5, 0, 0, 0),
  (10101, 101, '用户查询', 'F', NULL, NULL, 'system:user:list', NULL, 1, 0, 0, 0),
  (10102, 101, '用户新增', 'F', NULL, NULL, 'system:user:add', NULL, 2, 0, 0, 0),
  (10103, 101, '用户编辑', 'F', NULL, NULL, 'system:user:edit', NULL, 3, 0, 0, 0),
  (10104, 101, '用户删除', 'F', NULL, NULL, 'system:user:remove', NULL, 4, 0, 0, 0),
  (10105, 101, '用户启停', 'F', NULL, NULL, 'system:user:status', NULL, 5, 0, 0, 0),
  (10106, 101, '重置密码', 'F', NULL, NULL, 'system:user:reset', NULL, 6, 0, 0, 0),
  (10107, 101, '分配角色', 'F', NULL, NULL, 'system:user:assign', NULL, 7, 0, 0, 0),
  (10201, 102, '角色查询', 'F', NULL, NULL, 'system:role:list', NULL, 1, 0, 0, 0),
  (10202, 102, '角色新增', 'F', NULL, NULL, 'system:role:add', NULL, 2, 0, 0, 0),
  (10203, 102, '角色编辑', 'F', NULL, NULL, 'system:role:edit', NULL, 3, 0, 0, 0),
  (10204, 102, '角色删除', 'F', NULL, NULL, 'system:role:remove', NULL, 4, 0, 0, 0),
  (10205, 102, '角色启停', 'F', NULL, NULL, 'system:role:status', NULL, 5, 0, 0, 0),
  (10206, 102, '分配菜单与权限', 'F', NULL, NULL, 'system:role:assign', NULL, 6, 0, 0, 0),
  (10301, 103, '菜单查询', 'F', NULL, NULL, 'system:menu:list', NULL, 1, 0, 0, 0),
  (10302, 103, '菜单新增', 'F', NULL, NULL, 'system:menu:add', NULL, 2, 0, 0, 0),
  (10303, 103, '菜单编辑', 'F', NULL, NULL, 'system:menu:edit', NULL, 3, 0, 0, 0),
  (10304, 103, '菜单删除', 'F', NULL, NULL, 'system:menu:remove', NULL, 4, 0, 0, 0),
  (10401, 104, '部门查询', 'F', NULL, NULL, 'system:dept:list', NULL, 1, 0, 0, 0),
  (10402, 104, '部门新增', 'F', NULL, NULL, 'system:dept:add', NULL, 2, 0, 0, 0),
  (10403, 104, '部门编辑', 'F', NULL, NULL, 'system:dept:edit', NULL, 3, 0, 0, 0),
  (10404, 104, '部门删除', 'F', NULL, NULL, 'system:dept:remove', NULL, 4, 0, 0, 0),
  (10501, 105, '权限查询', 'F', NULL, NULL, 'system:permission:list', NULL, 1, 0, 0, 0),
  (10502, 105, '权限新增', 'F', NULL, NULL, 'system:permission:add', NULL, 2, 0, 0, 0),
  (10503, 105, '权限编辑', 'F', NULL, NULL, 'system:permission:edit', NULL, 3, 0, 0, 0),
  (10504, 105, '权限删除', 'F', NULL, NULL, 'system:permission:remove', NULL, 4, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_permission (id, code, name, menu_id, remark, deleted, create_by, update_by)
VALUES
  (1, 'system:user:list', '用户查询', 101, NULL, 0, 0, 0),
  (2, 'system:user:add', '用户新增', 101, NULL, 0, 0, 0),
  (3, 'system:user:edit', '用户编辑', 101, NULL, 0, 0, 0),
  (4, 'system:user:remove', '用户删除', 101, NULL, 0, 0, 0),
  (5, 'system:user:status', '用户启停', 101, NULL, 0, 0, 0),
  (6, 'system:user:reset', '重置密码', 101, NULL, 0, 0, 0),
  (7, 'system:user:assign', '分配角色', 101, NULL, 0, 0, 0),
  (8, 'system:role:list', '角色查询', 102, NULL, 0, 0, 0),
  (9, 'system:role:add', '角色新增', 102, NULL, 0, 0, 0),
  (10, 'system:role:edit', '角色编辑', 102, NULL, 0, 0, 0),
  (11, 'system:role:remove', '角色删除', 102, NULL, 0, 0, 0),
  (12, 'system:role:status', '角色启停', 102, NULL, 0, 0, 0),
  (13, 'system:role:assign', '分配菜单与权限', 102, NULL, 0, 0, 0),
  (14, 'system:menu:list', '菜单查询', 103, NULL, 0, 0, 0),
  (15, 'system:menu:add', '菜单新增', 103, NULL, 0, 0, 0),
  (16, 'system:menu:edit', '菜单编辑', 103, NULL, 0, 0, 0),
  (17, 'system:menu:remove', '菜单删除', 103, NULL, 0, 0, 0),
  (18, 'system:dept:list', '部门查询', 104, NULL, 0, 0, 0),
  (19, 'system:dept:add', '部门新增', 104, NULL, 0, 0, 0),
  (20, 'system:dept:edit', '部门编辑', 104, NULL, 0, 0, 0),
  (21, 'system:dept:remove', '部门删除', 104, NULL, 0, 0, 0),
  (22, 'system:permission:list', '权限查询', 105, NULL, 0, 0, 0),
  (23, 'system:permission:add', '权限新增', 105, NULL, 0, 0, 0),
  (24, 'system:permission:edit', '权限编辑', 105, NULL, 0, 0, 0),
  (25, 'system:permission:remove', '权限删除', 105, NULL, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_user_role (id, user_id, role_id, deleted, create_by, update_by)
VALUES (1, 1, 1, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_role_menu (id, role_id, menu_id, deleted, create_by, update_by)
VALUES
  (1, 1, 1, 0, 0, 0),
  (2, 1, 101, 0, 0, 0),
  (3, 1, 102, 0, 0, 0),
  (4, 1, 103, 0, 0, 0),
  (5, 1, 104, 0, 0, 0),
  (6, 1, 105, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO sys_role_permission (id, role_id, permission_id, deleted, create_by, update_by)
VALUES
  (1, 1, 1, 0, 0, 0),
  (2, 1, 2, 0, 0, 0),
  (3, 1, 3, 0, 0, 0),
  (4, 1, 4, 0, 0, 0),
  (5, 1, 5, 0, 0, 0),
  (6, 1, 6, 0, 0, 0),
  (7, 1, 7, 0, 0, 0),
  (8, 1, 8, 0, 0, 0),
  (9, 1, 9, 0, 0, 0),
  (10, 1, 10, 0, 0, 0),
  (11, 1, 11, 0, 0, 0),
  (12, 1, 12, 0, 0, 0),
  (13, 1, 13, 0, 0, 0),
  (14, 1, 14, 0, 0, 0),
  (15, 1, 15, 0, 0, 0),
  (16, 1, 16, 0, 0, 0),
  (17, 1, 17, 0, 0, 0),
  (18, 1, 18, 0, 0, 0),
  (19, 1, 19, 0, 0, 0),
  (20, 1, 20, 0, 0, 0),
  (21, 1, 21, 0, 0, 0),
  (22, 1, 22, 0, 0, 0),
  (23, 1, 23, 0, 0, 0),
  (24, 1, 24, 0, 0, 0),
  (25, 1, 25, 0, 0, 0)
ON DUPLICATE KEY UPDATE id = id;
