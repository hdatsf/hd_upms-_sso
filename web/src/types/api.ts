export interface ApiResult<T> {
  code: number;
  message: string;
  data: T;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
}

export interface PageQuery {
  current: number;
  size: number;
}

export type Status = 0 | 1;

/** 后端将 Long 序列化为字符串，前端统一用 string 承载 ID，避免精度丢失。 */
export type Id = string;
