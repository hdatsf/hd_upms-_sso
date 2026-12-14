package com.upms.backend.common.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 通用分页查询参数。GET 查询参数由 Spring MVC 绑定后交给 @Valid 校验。
 */
public class PageQuery {

    @Min(value = 1, message = "current 最小为1")
    private long current = 1;

    @Min(value = 1, message = "size 最小为1")
    @Max(value = 100, message = "size 最大为100")
    private long size = 10;

    public long getCurrent() {
        return current;
    }

    public void setCurrent(long current) {
        this.current = current;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }
}
