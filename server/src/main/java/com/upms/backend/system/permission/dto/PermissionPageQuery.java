package com.upms.backend.system.permission.dto;

import com.upms.backend.common.api.PageQuery;

public class PermissionPageQuery extends PageQuery {

    private String code;
    private String name;
    private Long menuId;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }
}
