package com.upms.gateway.support;

/**
 * 网关统一错误体，字段与后端 Result 保持一致。
 */
public record ApiError(int code, String message, Object data) {
}
