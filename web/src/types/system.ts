import type { Id, PageQuery, Status } from './api';

export interface UserVO {
  id: Id;
  username: string;
  nickname: string;
  deptId: Id;
  deptName: string;
  status: number;
  roleIds: Id[];
  roleNames: string[];
  createTime: string;
  updateTime: string;
}

export interface UserQuery extends PageQuery {
  username?: string;
  status?: number;
  deptId?: Id;
}

export interface UserCreatePayload {
  username: string;
  password?: string;
  nickname: string;
  deptId: Id;
  status: Status;
}

export interface UserUpdatePayload {
  username?: string;
  nickname: string;
  deptId: Id;
  status: Status;
}

export interface RoleVO {
  id: Id;
  roleName: string;
  roleCode: string;
  status: number;
  remark?: string;
  createTime: string;
  updateTime: string;
}

export interface RoleQuery extends PageQuery {
  roleName?: string;
  roleCode?: string;
  status?: number;
}

export interface RolePayload {
  roleName: string;
  roleCode: string;
  status: Status;
  remark?: string;
}

export interface RoleOption {
  id: Id;
  roleName: string;
  roleCode: string;
  status: number;
}

export type MenuType = 'M' | 'C' | 'F';

export interface MenuNode {
  id: Id;
  parentId: Id;
  menuName: string;
  menuType: MenuType;
  path?: string | null;
  component?: string | null;
  perms?: string | null;
  icon?: string | null;
  sort?: number | null;
  children?: MenuNode[];
}

export interface MenuPayload {
  parentId: Id;
  menuName: string;
  menuType: MenuType;
  path?: string;
  component?: string;
  perms?: string;
  icon?: string;
  sort?: number;
}

export interface DeptNode {
  id: Id;
  parentId: Id;
  deptName: string;
  sort?: number | null;
  children?: DeptNode[];
}

export interface DeptPayload {
  parentId: Id;
  deptName: string;
  sort?: number;
}

export interface PermissionVO {
  id: Id;
  code: string;
  name: string;
  menuId?: Id | null;
  menuName?: string | null;
  remark?: string | null;
  createTime: string;
  updateTime: string;
}

export interface PermissionQuery extends PageQuery {
  code?: string;
  name?: string;
  menuId?: Id;
}

export interface PermissionPayload {
  code: string;
  name: string;
  menuId?: Id | null;
  remark?: string;
}

export interface PermissionOption {
  id: Id;
  code: string;
  name: string;
  menuId?: Id | null;
}

export interface MenuOption {
  id: Id;
  menuName: string;
  parentId?: Id | null;
}
