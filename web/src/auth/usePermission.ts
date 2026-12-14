import { useMemo } from 'react';
import { useAuth } from './AuthContext';

export function usePermission() {
  const { permissions } = useAuth();
  const permissionSet = useMemo(() => new Set(permissions), [permissions]);
  return {
    hasPerm: (code?: string) => !!code && permissionSet.has(code),
    hasAny: (...codes: string[]) => codes.some((code) => permissionSet.has(code)),
  };
}
