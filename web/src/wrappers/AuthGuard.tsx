import { useEffect } from 'react';
import { Outlet, history, useLocation } from '@umijs/max';
import { useAuth } from '../auth/AuthContext';
import ErrorState from '../components/ErrorState';
import PageLoading from '../components/PageLoading';
import { getAccessToken } from '../utils/token';

/**
 * 路由守卫（Umi wrapper）：无 token 时跳转登录并携带回跳地址；有 token 但用户信息加载失败时展示错误态。
 * Umi4 的 wrapper 通过 <Outlet /> 渲染子路由，不能依赖 children。
 * 401 由 http 层统一刷新/跳转，这里只做首屏兜底。
 */
export default function AuthGuard() {
  const { user, loading, error, reload } = useAuth();
  const location = useLocation();
  const hasToken = !!getAccessToken();

  useEffect(() => {
    if (!hasToken) {
      const redirect = encodeURIComponent(`${location.pathname}${location.search}`);
      history.replace(`/login?redirect=${redirect}`);
    }
  }, [hasToken, location.pathname, location.search]);

  if (!hasToken) {
    return null;
  }
  if (loading && !user) {
    return <PageLoading />;
  }
  if (error && !user) {
    return <ErrorState message={error} onRetry={() => void reload()} />;
  }
  if (!user) {
    return null;
  }
  return <Outlet />;
}
