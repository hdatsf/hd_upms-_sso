import { http } from './http';
import type { PageResult } from '../types/api';
import type { RoleOption, RolePayload, RoleQuery, RoleVO } from '../types/system';

const BASE = '/system/role';

export const roleApi = {
  page: (query: RoleQuery) => http.get<PageResult<RoleVO>>(`${BASE}/page`, { ...query }),
  list: () => http.get<RoleOption[]>(`${BASE}/list`),
  create: (payload: RolePayload) => http.post<RoleVO>(BASE, payload),
  update: (id: string, payload: RolePayload) => http.put<void>(`${BASE}/${id}`, payload),
  remove: (id: string) => http.delete<void>(`${BASE}/${id}`),
  updateStatus: (id: string, status: number) => http.put<void>(`${BASE}/${id}/status`, { status }),
  menuIds: (id: string) => http.get<string[]>(`${BASE}/${id}/menus`),
  assignMenus: (id: string, menuIds: string[]) => http.put<void>(`${BASE}/${id}/menus`, { menuIds }),
  permissionIds: (id: string) => http.get<string[]>(`${BASE}/${id}/permissions`),
  assignPermissions: (id: string, permissionIds: string[]) =>
    http.put<void>(`${BASE}/${id}/permissions`, { permissionIds }),
};
