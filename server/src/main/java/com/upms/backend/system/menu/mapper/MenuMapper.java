package com.upms.backend.system.menu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upms.backend.system.menu.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MenuMapper extends BaseMapper<SysMenu> {

    @Select("SELECT COUNT(*) FROM sys_menu WHERE parent_id = #{parentId} AND deleted = 0")
    long countChildren(@Param("parentId") Long parentId);

    @Select("""
            SELECT DISTINCT m.*
              FROM sys_menu m
              JOIN sys_role_menu rm ON rm.menu_id = m.id AND rm.deleted = 0
              JOIN sys_role r ON r.id = rm.role_id AND r.deleted = 0 AND r.status = 1
              JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0
             WHERE ur.user_id = #{userId}
               AND m.deleted = 0
               AND m.menu_type IN ('M', 'C')
             ORDER BY m.sort ASC, m.id ASC
            """)
    List<SysMenu> selectAuthorizedMenus(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT m.*
              FROM sys_menu m
              JOIN sys_permission p ON p.code = m.perms AND p.deleted = 0 AND p.menu_id = m.parent_id
              JOIN sys_role_permission rp ON rp.permission_id = p.id AND rp.deleted = 0
              JOIN sys_role r ON r.id = rp.role_id AND r.deleted = 0 AND r.status = 1
              JOIN sys_user_role ur ON ur.role_id = r.id AND ur.deleted = 0
             WHERE ur.user_id = #{userId}
               AND m.deleted = 0
               AND m.menu_type = 'F'
             ORDER BY m.sort ASC, m.id ASC
            """)
    List<SysMenu> selectAuthorizedButtons(@Param("userId") Long userId);
}
