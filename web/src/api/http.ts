import axios, { type AxiosError, type AxiosRequestConfig, type AxiosResponse } from 'axios';
import type { ApiResult } from '../types/api';
import type { RefreshResult } from '../types/auth';
import { forceLogin } from '../utils/redirect';
import { getAccessToken, getRefreshToken, setAccessToken } from '../utils/token';

const rawBase = (process.env.API_BASE_URL ?? '/api').trim();
export const API_BASE_URL = rawBase.endsWith('/') ? rawBase.slice(0, -1) : rawBase;

export class ApiError extends Error {
  readonly code: number;

  constructor(code: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
  }
}

interface RetryConfig extends AxiosRequestConfig {
  _retry?: boolean;
}

const instance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
});

instance.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

function isLoginOrRefresh(url?: string): boolean {
  return !!url && (url.includes('/auth/login') || url.includes('/auth/refresh'));
}

function isLogout(url?: string): boolean {
  return !!url && url.includes('/auth/logout');
}

function fromResponseBody<T>(body: ApiResult<T> | undefined, fallbackCode: number): ApiError {
  const code = body && typeof body.code === 'number' ? body.code : fallbackCode;
  const message = body?.message || (code === 403 ? '无操作权限' : '请求失败，请稍后重试');
  return new ApiError(code, message);
}

function normalizeMessage(code: number, message?: string): string {
  if (code === 403) return '无操作权限';
  return message || '请求失败，请稍后重试';
}

let refreshPromise: Promise<string | null> | null = null;

async function requestRefresh(): Promise<string | null> {
  const refreshToken = getRefreshToken();
  if (!refreshToken) return null;
  try {
    const response = await axios.post<ApiResult<RefreshResult>>(
      `${API_BASE_URL}/auth/refresh`,
      { refreshToken },
      { timeout: 15_000, headers: { 'Content-Type': 'application/json' } },
    );
    const body = response.data;
    if (body?.code === 200 && body.data?.accessToken) {
      setAccessToken(body.data.accessToken);
      return body.data.accessToken;
    }
    return null;
  } catch {
    return null;
  }
}

function refreshAccessToken(): Promise<string | null> {
  if (!refreshPromise) {
    refreshPromise = requestRefresh().finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

async function handleUnauthorized<T>(config: RetryConfig, error: ApiError): Promise<T> {
  if (isLoginOrRefresh(config.url)) {
    throw error;
  }
  if (!config._retry && !isLogout(config.url)) {
    const accessToken = await refreshAccessToken();
    if (accessToken) {
      return execute<T>({ ...config, _retry: true }, false);
    }
  }
  forceLogin();
  throw error;
}

async function execute<T>(config: RetryConfig, allowRefresh: boolean): Promise<T> {
  let response: AxiosResponse<ApiResult<T>>;
  try {
    response = await instance.request<ApiResult<T>>(config);
  } catch (error) {
    const axiosError = error as AxiosError<ApiResult<T>>;
    const status = axiosError.response?.status;
    const apiError = fromResponseBody(axiosError.response?.data, status ?? 500);
    if (status === 401 || apiError.code === 401) {
      if (allowRefresh) {
        return handleUnauthorized<T>(config, new ApiError(401, apiError.message));
      }
      forceLogin();
      throw new ApiError(401, apiError.message);
    }
    if (status === undefined) {
      throw new ApiError(500, '网络异常，请检查网络或服务是否可用');
    }
    throw new ApiError(apiError.code, normalizeMessage(apiError.code, apiError.message));
  }

  const body = response.data;
  if (!body || typeof body.code !== 'number') {
    throw new ApiError(500, '响应格式异常');
  }
  if (body.code === 200) {
    return body.data;
  }
  if (body.code === 401) {
    if (allowRefresh) {
      return handleUnauthorized<T>(config, new ApiError(401, body.message || '登录已过期'));
    }
    forceLogin();
    throw new ApiError(401, body.message || '登录已过期');
  }
  throw new ApiError(body.code, normalizeMessage(body.code, body.message));
}

export function request<T>(config: AxiosRequestConfig): Promise<T> {
  return execute<T>({ ...config }, true);
}

export const http = {
  get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
    return request<T>({ method: 'GET', url, params });
  },
  post<T>(url: string, data?: unknown): Promise<T> {
    return request<T>({ method: 'POST', url, data });
  },
  put<T>(url: string, data?: unknown): Promise<T> {
    return request<T>({ method: 'PUT', url, data });
  },
  delete<T>(url: string): Promise<T> {
    return request<T>({ method: 'DELETE', url });
  },
};
