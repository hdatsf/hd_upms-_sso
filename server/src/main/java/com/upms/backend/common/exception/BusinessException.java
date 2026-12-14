package com.upms.backend.common.exception;

/**
 * 可读业务异常。默认 HTTP 200，业务码由 code 决定。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(400, message);
    }

    public int getCode() {
        return code;
    }
}
