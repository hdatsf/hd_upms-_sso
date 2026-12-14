package com.upms.backend.system.dept.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upms.backend.system.dept.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DeptMapper extends BaseMapper<SysDept> {

    @Select("SELECT COUNT(*) FROM sys_dept WHERE parent_id = #{parentId} AND deleted = 0")
    long countChildren(@Param("parentId") Long parentId);

    @Select("SELECT COUNT(*) FROM sys_user WHERE dept_id = #{deptId} AND deleted = 0")
    long countUsers(@Param("deptId") Long deptId);
}
