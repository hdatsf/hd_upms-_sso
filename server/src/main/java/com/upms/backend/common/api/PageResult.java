package com.upms.backend.common.api;

import java.util.List;

/**
 * 分页响应体。total/size/current 使用原始 long，Jackson 序列化为 JSON 数字；
 * records 为空时固定返回空列表。
 */
public record PageResult<T>(List<T> records, long total, long size, long current) {

    public static <T> PageResult<T> of(List<T> records, long total, long size, long current) {
        return new PageResult<>(records == null ? List.of() : records, total, size, current);
    }
}
