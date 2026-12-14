package com.upms.backend.system.role.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RolePermissionAssignRequest(
        @NotNull(message = "permissionIds 不能为空")
        List<Long> permissionIds) {
}
