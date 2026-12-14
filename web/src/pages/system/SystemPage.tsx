import { Suspense, useEffect } from 'react';
import { history, useLocation } from '@umijs/max';
import { useAuth } from '../../auth/AuthContext';
import ErrorState from '../../components/ErrorState';
import PageLoading from '../../components/PageLoading';
import { findMenuByPath, firstAccessiblePath } from '../../utils/menu';
import Forbidden from '../Forbidden';
import NotFound from '../NotFound';
import { resolvePage, routeManifest } from '../../routes/pageMap';

export default function SystemPage() {
  const { menus, menusError, loading, reload } = useAuth();
  const location = useLocation();
  const isIndex = location.pathname === '/system' || location.pathname === '/system/';

  useEffect(() => {
    if (isIndex && !loading) {
      const target = firstAccessiblePath(menus);
      if (target) {
        history.replace(target);
      }
    }
  }, [isIndex, loading, menus]);

  if (loading) {
    return <PageLoading />;
  }
  if (menusError) {
    return <ErrorState message={menusError} onRetry={reload} />;
  }
  if (isIndex) {
    return <PageLoading text="正在跳转..." />;
  }

  const menu = findMenuByPath(menus, location.pathname);
  if (menu) {
    const Page = resolvePage(menu.component);
    if (!Page) {
      return <NotFound />;
    }
    return (
      <Suspense fallback={<PageLoading />}>
        <Page />
      </Suspense>
    );
  }

  if (routeManifest[location.pathname]) {
    return <Forbidden />;
  }
  return <NotFound />;
}
