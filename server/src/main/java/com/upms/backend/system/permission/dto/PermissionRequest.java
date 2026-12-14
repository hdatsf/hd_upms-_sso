package com.upms.backend.system.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank(message = "权限码不能为空")
        @Size(max = 100, message = "权限码长度不能超过100")
        @Pattern(regexp = "^\\S+$", message = "权限码不能包含空白字符")
        String code,

        @NotBlank(message = "权限名称不能为空")
        @Size(max = 50, message = "权限名称长度不能超过50")
        String name,

        Long menuId,

        @Size(max = 255, message = "备注长度不能超过255")
        String remark) {
}
