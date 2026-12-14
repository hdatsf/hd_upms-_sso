import { defineConfig } from '@umijs/max';

// dev server 端口：Umi 默认 8000，可用 PORT 覆盖（protect from WEB_PORT/PORT mismatch 见 README）。
const GATEWAY_URL = process.env.GATEWAY_URL || 'http://127.0.0.1:7000';

export default defineConfig({
  antd: {},
  model: {},
  initialState: {},
  layout: false,
  history: { type: 'browser' },
  routes: [
    { path: '/login', component: './Login' },
    {
      path: '/',
      component: '@/layouts/BasicLayout',
      wrappers: ['@/wrappers/AuthGuard'],
      routes: [
        { path: '/', redirect: '/dashboard' },
        { path: '/dashboard', component: './Dashboard' },
        { path: '/system', component: './system/SystemPage' },
        { path: '/system/*', component: './system/SystemPage' },
        { path: '/403', component: './Forbidden' },
        { path: '/404', component: './NotFound' },
        // 兼容历史入口，统一重定向到系统管理页面。
        { path: '/users', redirect: '/system/user' },
        { path: '/roles', redirect: '/system/role' },
        { path: '/departments', redirect: '/system/dept' },
        { path: '/permissions', redirect: '/system/permission' },
        { path: '*', component: './NotFound' },
      ],
    },
    { path: '*', component: './NotFound', wrappers: ['@/wrappers/AuthGuard'] },
  ],
  proxy: {
    '/api': {
      target: GATEWAY_URL,
      changeOrigin: true,
    },
  },
  // Umi dev server 端口由 PORT 环境变量控制（默认 8000），启动命令见 README。
  devtool: process.env.NODE_ENV === 'production' ? false : 'source-map',
  define: {
    'process.env.API_BASE_URL': process.env.API_BASE_URL || '/api',
  },
  npmClient: 'npm',
});
