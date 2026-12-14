package com.upms.backend.system.user.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UserRoleAssignRequest(
        @NotNull(message = "roleIds 不能为空")
        List<Long> roleIds) {
}
