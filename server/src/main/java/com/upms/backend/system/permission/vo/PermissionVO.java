package com.upms.backend.system.permission.vo;

import java.time.LocalDateTime;

public record PermissionVO(
        Long id,
        String code,
        String name,
        Long menuId,
        String menuName,
        String remark,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
