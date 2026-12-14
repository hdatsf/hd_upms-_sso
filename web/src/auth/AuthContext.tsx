import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { authApi } from '../api/auth';
import { ApiError } from '../api/http';
import type { LoginPayload, UserInfo } from '../types/auth';
import type { MenuNode } from '../types/system';
import { errorMessage } from '../utils/error';
import { clearTokens, getAccessToken, setTokens } from '../utils/token';

interface AuthState {
  user: UserInfo | null;
  menus: MenuNode[];
  permissions: string[];
  loading: boolean;
  error: string | null;
  menusError: string | null;
}

interface AuthContextValue extends AuthState {
  login: (payload: LoginPayload) => Promise<void>;
  logout: () => Promise<void>;
  reload: () => Promise<void>;
}

const EMPTY_STATE: AuthState = {
  user: null,
  menus: [],
  permissions: [],
  loading: false,
  error: null,
  menusError: null,
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>(() => ({
    ...EMPTY_STATE,
    loading: !!getAccessToken(),
  }));
  const sequence = useRef(0);

  const load = useCallback(async () => {
    const current = ++sequence.current;
    if (!getAccessToken()) {
      setState(EMPTY_STATE);
      return;
    }
    setState((prev) => ({ ...prev, loading: true, error: null, menusError: null }));
    try {
      const user = await authApi.userInfo();
      if (current !== sequence.current) return;
      setState({
        user,
        menus: [],
        permissions: user.permissions ?? [],
        loading: true,
        error: null,
        menusError: null,
      });
      try {
        const menus = await authApi.menus();
        if (current !== sequence.current) return;
        setState({
          user,
          menus: menus ?? [],
          permissions: user.permissions ?? [],
          loading: false,
          error: null,
          menusError: null,
        });
      } catch (menuError) {
        if (current !== sequence.current) return;
        if (menuError instanceof ApiError && menuError.code === 401) {
          clearTokens();
          setState(EMPTY_STATE);
          return;
        }
        setState({
          user,
          menus: [],
          permissions: user.permissions ?? [],
          loading: false,
          error: null,
          menusError: errorMessage(menuError),
        });
      }
    } catch (loadError) {
      if (current !== sequence.current) return;
      if (loadError instanceof ApiError && loadError.code === 401) {
        clearTokens();
        setState(EMPTY_STATE);
        return;
      }
      setState({
        ...EMPTY_STATE,
        error: errorMessage(loadError),
      });
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const login = useCallback(
    async (payload: LoginPayload) => {
      const result = await authApi.login(payload);
      setTokens(result.accessToken, result.refreshToken);
      await load();
    },
    [load],
  );

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // 登出失败也要清理本地状态，避免残留 token。
    }
    clearTokens();
    sequence.current += 1;
    setState(EMPTY_STATE);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ ...state, login, logout, reload: load }),
    [state, login, logout, load],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return context;
}
