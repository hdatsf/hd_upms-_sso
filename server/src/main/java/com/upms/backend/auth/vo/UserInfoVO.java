package com.upms.backend.auth.vo;

import java.util.List;

public record UserInfoVO(
        Long id,
        String username,
        String nickname,
        Long deptId,
        String deptName,
        Integer status,
        List<RoleInfo> roles,
        List<String> permissions) {

    public record RoleInfo(Long id, String roleCode, String roleName) {
    }
}
