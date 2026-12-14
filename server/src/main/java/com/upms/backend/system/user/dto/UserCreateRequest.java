package com.upms.backend.system.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "用户名不能为空")
        @Pattern(regexp = "^[0-9]{6}$", message = "用户名必须为6位数字")
        String username,

        @Size(min = 6, max = 64, message = "密码长度必须为6-64位")
        String password,

        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称长度不能超过50")
        String nickname,

        @NotNull(message = "所属部门不能为空")
        Long deptId,

        @Min(value = 0, message = "状态值必须为0或1")
        @Max(value = 1, message = "状态值必须为0或1")
        Integer status) {
}
