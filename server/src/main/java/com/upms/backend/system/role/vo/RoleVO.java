package com.upms.backend.system.role.vo;

import java.time.LocalDateTime;

public record RoleVO(
        Long id,
        String roleName,
        String roleCode,
        Integer status,
        String remark,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
