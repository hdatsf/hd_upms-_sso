package com.upms.backend.common.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 启停请求体，status 仅允许 0/1。
 */
public record StatusRequest(
        @NotNull(message = "状态值不能为空")
        @Min(value = 0, message = "状态值必须为0或1")
        @Max(value = 1, message = "状态值必须为0或1")
        Integer status) {
}
