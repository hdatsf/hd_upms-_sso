import { http } from './http';
import type { MenuNode, MenuPayload } from '../types/system';

const BASE = '/system/menu';

export const menuApi = {
  tree: () => http.get<MenuNode[]>(`${BASE}/tree`),
  create: (payload: MenuPayload) => http.post<MenuNode>(BASE, payload),
  update: (id: string, payload: MenuPayload) => http.put<void>(`${BASE}/${id}`, payload),
  remove: (id: string) => http.delete<void>(`${BASE}/${id}`),
};
