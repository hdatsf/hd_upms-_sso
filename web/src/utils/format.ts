export function formatDateTime(value?: string | null): string {
  if (!value) return '-';
  return value.replace('T', ' ').slice(0, 19);
}

export function displayText(value?: string | null): string {
  return value && value.trim() ? value : '-';
}
