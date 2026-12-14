import type { ReactNode } from 'react';
import { App as AntdApp, ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { AuthProvider } from './auth/AuthContext';

export async function getInitialState(): Promise<Record<string, never>> {
  return {};
}

/**
 * Umi 运行时入口：统一中文文案、主题与全局消息容器（页面通过 AntdApp.useApp() 获取 message）。
 */
export function rootContainer(container: ReactNode) {
  return (
    <ConfigProvider locale={zhCN} theme={{ token: { colorPrimary: '#1677ff' } }}>
      <AntdApp>
        <AuthProvider>{container}</AuthProvider>
      </AntdApp>
    </ConfigProvider>
  );
}
