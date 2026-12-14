import { http } from './http';
import type { PageResult } from '../types/api';
import type {
  MenuOption,
  PermissionOption,
  PermissionPayload,
  PermissionQuery,
  PermissionVO,
} from '../types/system';

const BASE = '/system/permission';

export const permissionApi = {
  page: (query: PermissionQuery) => http.get<PageResult<PermissionVO>>(`${BASE}/page`, { ...query }),
  list: (menuId?: string) => http.get<PermissionOption[]>(`${BASE}/list`, menuId ? { menuId } : undefined),
  menuOptions: () => http.get<MenuOption[]>(`${BASE}/menu-options`),
  create: (payload: PermissionPayload) => http.post<PermissionVO>(BASE, payload),
  update: (id: string, payload: PermissionPayload) => http.put<void>(`${BASE}/${id}`, payload),
  remove: (id: string) => http.delete<void>(`${BASE}/${id}`),
};
