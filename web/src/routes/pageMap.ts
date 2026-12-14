import { lazy, type ComponentType, type LazyExoticComponent } from 'react';

export const pageMap: Record<string, LazyExoticComponent<ComponentType>> = {
  'system/user': lazy(() => import('../pages/system/User')),
  'system/role': lazy(() => import('../pages/system/Role')),
  'system/menu': lazy(() => import('../pages/system/Menu')),
  'system/dept': lazy(() => import('../pages/system/Dept')),
  'system/permission': lazy(() => import('../pages/system/Permission')),
};

/** 已知页面路径：用于区分“已登录但未授权（403）”与“未知路径（404）”。 */
export const routeManifest: Record<string, string> = {
  '/system/user': 'system/user',
  '/system/role': 'system/role',
  '/system/menu': 'system/menu',
  '/system/dept': 'system/dept',
  '/system/permission': 'system/permission',
};

export function resolvePage(component?: string | null): LazyExoticComponent<ComponentType> | undefined {
  if (!component) return undefined;
  const key = component.replace(/^\/+/, '');
  return pageMap[key];
}
