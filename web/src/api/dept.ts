import { http } from './http';
import type { DeptNode, DeptPayload } from '../types/system';

const BASE = '/system/dept';

export const deptApi = {
  tree: () => http.get<DeptNode[]>(`${BASE}/tree`),
  create: (payload: DeptPayload) => http.post<DeptNode>(BASE, payload),
  update: (id: string, payload: DeptPayload) => http.put<void>(`${BASE}/${id}`, payload),
  remove: (id: string) => http.delete<void>(`${BASE}/${id}`),
};
