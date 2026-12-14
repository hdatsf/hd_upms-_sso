-- ============================================================
-- UPMS schema V1 (MySQL 8.0, utf8mb4)
-- 说明：不建外键；逻辑删除；审计字段由应用填充。
-- 本脚本可重复执行（CREATE TABLE IF NOT EXISTS）。
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_dept (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id   BIGINT       NOT NULL DEFAULT 0,
  dept_name   VARCHAR(50)  NOT NULL,
  sort        INT          NOT NULL DEFAULT 0,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT       NOT NULL DEFAULT 0,
  update_by   BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_dept_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  role_name   VARCHAR(50)  NOT NULL,
  role_code   VARCHAR(50)  NOT NULL,
  status      TINYINT      NOT NULL DEFAULT 1,
  remark      VARCHAR(255) DEFAULT NULL,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT       NOT NULL DEFAULT 0,
  update_by   BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code),
  KEY idx_role_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_menu (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id   BIGINT       NOT NULL DEFAULT 0,
  menu_name   VARCHAR(50)  NOT NULL,
  menu_type   CHAR(1)      NOT NULL,
  path        VARCHAR(200) DEFAULT NULL,
  component   VARCHAR(200) DEFAULT NULL,
  perms       VARCHAR(100) DEFAULT NULL,
  icon        VARCHAR(100) DEFAULT NULL,
  sort        INT          NOT NULL DEFAULT 0,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT       NOT NULL DEFAULT 0,
  update_by   BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_menu_parent (parent_id),
  KEY idx_menu_type (menu_type),
  KEY idx_menu_perms (perms)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_permission (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  code        VARCHAR(100) NOT NULL,
  name        VARCHAR(50)  NOT NULL,
  menu_id     BIGINT       DEFAULT NULL,
  remark      VARCHAR(255) DEFAULT NULL,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT       NOT NULL DEFAULT 0,
  update_by   BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_code (code),
  KEY idx_permission_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  username    VARCHAR(32)  NOT NULL,
  password    VARCHAR(100) NOT NULL,
  nickname    VARCHAR(50)  NOT NULL,
  dept_id     BIGINT       NOT NULL,
  status      TINYINT      NOT NULL DEFAULT 1,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT       NOT NULL DEFAULT 0,
  update_by   BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_dept (dept_id),
  KEY idx_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_user_role (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  user_id     BIGINT   NOT NULL,
  role_id     BIGINT   NOT NULL,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT   NOT NULL DEFAULT 0,
  update_by   BIGINT   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_role_menu (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  role_id     BIGINT   NOT NULL,
  menu_id     BIGINT   NOT NULL,
  deleted     TINYINT  NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by   BIGINT   NOT NULL DEFAULT 0,
  update_by   BIGINT   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_menu (role_id, menu_id),
  KEY idx_role_menu_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_role_permission (
  id            BIGINT   NOT NULL AUTO_INCREMENT,
  role_id       BIGINT   NOT NULL,
  permission_id BIGINT   NOT NULL,
  deleted       TINYINT  NOT NULL DEFAULT 0,
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  create_by     BIGINT   NOT NULL DEFAULT 0,
  update_by     BIGINT   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_permission (role_id, permission_id),
  KEY idx_role_permission_perm (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
