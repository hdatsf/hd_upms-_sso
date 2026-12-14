import { clearTokens } from './token';

let redirecting = false;

/** 只接受站内绝对路径，避免开放重定向。 */
export function safeRedirect(value: string | null | undefined, fallback = '/dashboard'): string {
  if (!value) return fallback;
  if (!value.startsWith('/') || value.startsWith('//')) return fallback;
  return value;
}

export function currentLocation(): string {
  return `${window.location.pathname}${window.location.search}`;
}

export function forceLogin(): void {
  clearTokens();
  if (window.location.pathname === '/login') {
    return;
  }
  if (redirecting) {
    return;
  }
  redirecting = true;
  const redirect = encodeURIComponent(currentLocation());
  window.location.replace(`/login?redirect=${redirect}`);
}
