package com.upms.backend.system.permission.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upms.backend.system.permission.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PermissionMapper extends BaseMapper<SysPermission> {

    @Select("SELECT COUNT(*) FROM sys_permission WHERE code = #{code}")
    long countByCodeIncludeDeleted(@Param("code") String code);

    @Select("SELECT COUNT(*) FROM sys_menu WHERE perms = #{code} AND menu_type = 'F' AND deleted = 0")
    long countFMenusByPerm(@Param("code") String code);
}
