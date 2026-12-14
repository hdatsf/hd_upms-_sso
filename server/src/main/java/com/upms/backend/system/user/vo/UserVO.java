package com.upms.backend.system.user.vo;

import java.time.LocalDateTime;
import java.util.List;

public record UserVO(
        Long id,
        String username,
        String nickname,
        Long deptId,
        String deptName,
        Integer status,
        List<Long> roleIds,
        List<String> roleNames,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
