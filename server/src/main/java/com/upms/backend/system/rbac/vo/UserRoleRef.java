package com.upms.backend.system.rbac.vo;

/**
 * 批量查询用户-角色关联的扁平结果，用于用户分页一次取回角色，避免 N+1。
 */
public class UserRoleRef {

    private Long userId;
    private Long roleId;
    private String roleName;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }
}
