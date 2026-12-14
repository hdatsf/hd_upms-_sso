package com.upms.backend.system.role.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RoleMenuAssignRequest(
        @NotNull(message = "menuIds 不能为空")
        List<Long> menuIds) {
}
