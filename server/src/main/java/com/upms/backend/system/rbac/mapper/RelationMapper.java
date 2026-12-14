package com.upms.backend.system.rbac.mapper;

import com.upms.backend.system.role.entity.SysRole;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 三张关联表的读写。关联表唯一索引只覆盖业务对，因此重新授权使用
 * “恢复既有行 deleted=1 → 0，影响 0 行才插入”的替换式实现。
 */
@Mapper
public interface RelationMapper {

    /**
     * 对父资源行加排他锁，用于串行化同一角色/用户的替换式授权。
     * <p>“先失效旧关联、再恢复/插入新关联”的写法会让并发事务在关联表唯一索引上
     * 以不同顺序取锁而触发 InnoDB 死锁；在事务开始时锁住父行，使同一角色的
     * 并发授权请求排队执行，可彻底消除该死锁。</p>
     */
    @Select("SELECT id FROM sys_role WHERE id = #{roleId} AND deleted = 0 FOR UPDATE")
    Long lockRole(@Param("roleId") Long roleId);

    /** 对用户行加排他锁，串行化同一用户的角色替换式授权，语义同 {@link #lockRole(Long)}。 */
    @Select("SELECT id FROM sys_user WHERE id = #{userId} AND deleted = 0 FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    @Select("SELECT role_id FROM sys_user_role WHERE user_id = #{userId} AND deleted = 0 ORDER BY role_id")
    List<Long> selectRoleIdsByUser(@Param("userId") Long userId);

    @Select("""
            SELECT r.* FROM sys_role r
              JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0
             WHERE ur.user_id = #{userId} AND r.deleted = 0
             ORDER BY r.id ASC
            """)
    List<SysRole> selectRolesByUser(@Param("userId") Long userId);

    @Select("""
            SELECT r.* FROM sys_role r
              JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0
             WHERE ur.user_id = #{userId} AND r.deleted = 0 AND r.status = 1
             ORDER BY r.id ASC
            """)
    List<SysRole> selectEnabledRolesByUser(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT p.code
              FROM sys_permission p
              JOIN sys_role_permission rp ON rp.permission_id = p.id AND rp.deleted = 0
              JOIN sys_role r ON r.id = rp.role_id AND r.deleted = 0 AND r.status = 1
              JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0
             WHERE ur.user_id = #{userId} AND p.deleted = 0
             ORDER BY p.code ASC
            """)
    List<String> selectPermissionCodesByUser(@Param("userId") Long userId);

    @Select("""
            SELECT rm.menu_id FROM sys_role_menu rm
              JOIN sys_menu m ON m.id = rm.menu_id AND m.deleted = 0
             WHERE rm.role_id = #{roleId} AND rm.deleted = 0
             ORDER BY rm.menu_id
            """)
    List<Long> selectMenuIdsByRole(@Param("roleId") Long roleId);

    @Select("""
            SELECT rp.permission_id FROM sys_role_permission rp
              JOIN sys_permission p ON p.id = rp.permission_id AND p.deleted = 0
             WHERE rp.role_id = #{roleId} AND rp.deleted = 0
             ORDER BY rp.permission_id
            """)
    List<Long> selectPermissionIdsByRole(@Param("roleId") Long roleId);

    @Select("""
            <script>
            SELECT ur.user_id AS userId, ur.role_id AS roleId, r.role_name AS roleName
              FROM sys_user_role ur
              JOIN sys_role r ON r.id = ur.role_id AND r.deleted = 0
             WHERE ur.deleted = 0 AND ur.user_id IN
               <foreach collection="userIds" item="userId" open="(" separator="," close=")">
                 #{userId}
               </foreach>
             ORDER BY ur.user_id, ur.role_id
            </script>
            """)
    List<com.upms.backend.system.rbac.vo.UserRoleRef> selectRolesByUserIds(@Param("userIds") List<Long> userIds);

    @Select("""
            SELECT COUNT(*) FROM sys_user_role ur
              JOIN sys_user u ON u.id = ur.user_id AND u.deleted = 0
             WHERE ur.role_id = #{roleId} AND ur.deleted = 0
            """)
    long countActiveUsersByRole(@Param("roleId") Long roleId);

    @Select("""
            SELECT COUNT(*) FROM sys_role_permission rp
              JOIN sys_role r ON r.id = rp.role_id AND r.deleted = 0
             WHERE rp.permission_id = #{permissionId} AND rp.deleted = 0
            """)
    long countActiveRolesByPermission(@Param("permissionId") Long permissionId);

    @Update("UPDATE sys_user_role SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE user_id = #{userId} AND deleted = 0")
    int deactivateUserRoles(@Param("userId") Long userId, @Param("operator") Long operator);

    @Update("UPDATE sys_user_role SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE role_id = #{roleId} AND deleted = 0")
    int deactivateUserRolesByRole(@Param("roleId") Long roleId, @Param("operator") Long operator);

    @Update("UPDATE sys_role_menu SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE role_id = #{roleId} AND deleted = 0")
    int deactivateRoleMenus(@Param("roleId") Long roleId, @Param("operator") Long operator);

    @Update("UPDATE sys_role_menu SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE menu_id = #{menuId} AND deleted = 0")
    int deactivateRoleMenusByMenu(@Param("menuId") Long menuId, @Param("operator") Long operator);

    @Update("UPDATE sys_role_permission SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE role_id = #{roleId} AND deleted = 0")
    int deactivateRolePermissions(@Param("roleId") Long roleId, @Param("operator") Long operator);

    @Update("UPDATE sys_role_permission SET deleted = 1, update_time = CURRENT_TIMESTAMP, update_by = #{operator} WHERE permission_id = #{permissionId} AND deleted = 0")
    int deactivateRolePermissionsByPermission(@Param("permissionId") Long permissionId, @Param("operator") Long operator);

    @Update("""
            UPDATE sys_user_role SET deleted = 0, update_time = CURRENT_TIMESTAMP, update_by = #{operator}
             WHERE user_id = #{userId} AND role_id = #{roleId} AND deleted = 1
            """)
    int restoreUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("operator") Long operator);

    @Update("""
            UPDATE sys_role_menu SET deleted = 0, update_time = CURRENT_TIMESTAMP, update_by = #{operator}
             WHERE role_id = #{roleId} AND menu_id = #{menuId} AND deleted = 1
            """)
    int restoreRoleMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId, @Param("operator") Long operator);

    @Update("""
            UPDATE sys_role_permission SET deleted = 0, update_time = CURRENT_TIMESTAMP, update_by = #{operator}
             WHERE role_id = #{roleId} AND permission_id = #{permissionId} AND deleted = 1
            """)
    int restoreRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId, @Param("operator") Long operator);

    @Insert("""
            INSERT INTO sys_user_role(user_id, role_id, deleted, create_time, update_time, create_by, update_by)
            VALUES(#{userId}, #{roleId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, #{operator}, #{operator})
            """)
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("operator") Long operator);

    @Insert("""
            INSERT INTO sys_role_menu(role_id, menu_id, deleted, create_time, update_time, create_by, update_by)
            VALUES(#{roleId}, #{menuId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, #{operator}, #{operator})
            """)
    int insertRoleMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId, @Param("operator") Long operator);

    @Insert("""
            INSERT INTO sys_role_permission(role_id, permission_id, deleted, create_time, update_time, create_by, update_by)
            VALUES(#{roleId}, #{permissionId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, #{operator}, #{operator})
            """)
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId, @Param("operator") Long operator);
}
