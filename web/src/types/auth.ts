import type { Id } from './api';

export interface LoginPayload {
  username: string;
  password: string;
}

export interface LoginResult {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  refreshExpiresIn: number;
}

export interface RefreshResult {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface UserRoleInfo {
  id: Id;
  roleCode: string;
  roleName: string;
}

export interface UserInfo {
  id: Id;
  username: string;
  nickname: string;
  deptId: Id;
  deptName: string;
  status: number;
  roles: UserRoleInfo[];
  permissions: string[];
}
