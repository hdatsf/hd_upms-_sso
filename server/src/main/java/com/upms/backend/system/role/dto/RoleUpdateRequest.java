package com.upms.backend.system.role.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(
        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称长度不能超过50")
        String roleName,

        @NotBlank(message = "角色编码不能为空")
        @Size(max = 50, message = "角色编码长度不能超过50")
        @Pattern(regexp = "^[A-Za-z0-9_:-]+$", message = "角色编码格式不正确")
        String roleCode,

        @NotNull(message = "状态值不能为空")
        @Min(value = 0, message = "状态值必须为0或1")
        @Max(value = 1, message = "状态值必须为0或1")
        Integer status,

        @Size(max = 255, message = "备注长度不能超过255")
        String remark) {
}
