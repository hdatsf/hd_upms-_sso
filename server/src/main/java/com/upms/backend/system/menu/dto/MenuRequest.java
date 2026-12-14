package com.upms.backend.system.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MenuRequest(
        Long parentId,

        @NotBlank(message = "菜单名称不能为空")
        @Size(max = 50, message = "菜单名称长度不能超过50")
        String menuName,

        @NotBlank(message = "菜单类型不能为空")
        @Pattern(regexp = "^[MCF]$", message = "菜单类型必须为M/C/F")
        String menuType,

        @Size(max = 200, message = "路由地址长度不能超过200")
        String path,

        @Size(max = 200, message = "组件路径长度不能超过200")
        String component,

        @Size(max = 100, message = "权限码长度不能超过100")
        String perms,

        @Size(max = 100, message = "图标长度不能超过100")
        String icon,

        Integer sort) {
}
