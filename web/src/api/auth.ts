import { http } from './http';
import type { LoginPayload, LoginResult, RefreshResult, UserInfo } from '../types/auth';
import type { MenuNode } from '../types/system';

export const authApi = {
  login: (payload: LoginPayload) => http.post<LoginResult>('/auth/login', payload),
  refresh: (refreshToken: string) => http.post<RefreshResult>('/auth/refresh', { refreshToken }),
  logout: () => http.post<void>('/auth/logout'),
  userInfo: () => http.get<UserInfo>('/auth/userinfo'),
  menus: () => http.get<MenuNode[]>('/auth/menus'),
};
