package com.upms.backend.common.exception;

/**
 * 已认证但无权限，业务码 403。
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException() {
        super("无操作权限");
    }

    public ForbiddenException(String message) {
        super(message);
    }
}
