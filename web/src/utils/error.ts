import { ApiError } from '../api/http';

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message || '请求失败，请稍后重试';
  }
  if (error instanceof Error) {
    return error.message || '请求失败，请稍后重试';
  }
  return '请求失败，请稍后重试';
}
