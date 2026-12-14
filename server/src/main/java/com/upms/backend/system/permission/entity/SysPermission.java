package com.upms.backend.system.permission.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.upms.backend.common.entity.BaseEntity;

@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    private String code;
    private String name;
    private Long menuId;
    private String remark;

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

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
