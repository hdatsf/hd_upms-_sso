import { http } from './http';
import type { PageResult } from '../types/api';
import type { UserCreatePayload, UserQuery, UserUpdatePayload, UserVO } from '../types/system';

const BASE = '/system/user';

export const userApi = {
  page: (query: UserQuery) => http.get<PageResult<UserVO>>(`${BASE}/page`, { ...query }),
  detail: (id: string) => http.get<UserVO>(`${BASE}/${id}`),
  create: (payload: UserCreatePayload) => http.post<UserVO>(BASE, payload),
  update: (id: string, payload: UserUpdatePayload) => http.put<void>(`${BASE}/${id}`, payload),
  remove: (id: string) => http.delete<void>(`${BASE}/${id}`),
  updateStatus: (id: string, status: number) => http.put<void>(`${BASE}/${id}/status`, { status }),
  resetPassword: (id: string) => http.put<void>(`${BASE}/${id}/password/reset`),
  roleIds: (id: string) => http.get<string[]>(`${BASE}/${id}/roles`),
  assignRoles: (id: string, roleIds: string[]) => http.put<void>(`${BASE}/${id}/roles`, { roleIds }),
};
