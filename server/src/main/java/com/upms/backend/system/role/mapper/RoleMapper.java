package com.upms.backend.system.role.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upms.backend.system.role.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RoleMapper extends BaseMapper<SysRole> {

    @Select("SELECT COUNT(*) FROM sys_role WHERE role_code = #{roleCode}")
    long countByCodeIncludeDeleted(@Param("roleCode") String roleCode);
}
