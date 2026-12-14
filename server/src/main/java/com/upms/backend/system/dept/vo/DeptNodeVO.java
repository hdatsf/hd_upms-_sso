package com.upms.backend.system.dept.vo;

import com.upms.backend.system.dept.entity.SysDept;

import java.util.ArrayList;
import java.util.List;

public record DeptNodeVO(
        Long id,
        Long parentId,
        String deptName,
        Integer sort,
        List<DeptNodeVO> children) {

    public static DeptNodeVO of(SysDept dept) {
        return new DeptNodeVO(dept.getId(), dept.getParentId(), dept.getDeptName(),
                dept.getSort(), new ArrayList<>());
    }
}
