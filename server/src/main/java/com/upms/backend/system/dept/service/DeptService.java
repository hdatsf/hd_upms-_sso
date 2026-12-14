package com.upms.backend.system.dept.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.system.dept.dto.DeptRequest;
import com.upms.backend.system.dept.entity.SysDept;
import com.upms.backend.system.dept.mapper.DeptMapper;
import com.upms.backend.system.dept.vo.DeptNodeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeptService {

    private final DeptMapper deptMapper;

    public DeptService(DeptMapper deptMapper) {
        this.deptMapper = deptMapper;
    }

    public List<DeptNodeVO> tree() {
        List<SysDept> depts = deptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        Map<Long, DeptNodeVO> nodes = new LinkedHashMap<>();
        for (SysDept dept : depts) {
            nodes.put(dept.getId(), DeptNodeVO.of(dept));
        }
        List<DeptNodeVO> roots = new ArrayList<>();
        for (DeptNodeVO node : nodes.values()) {
            DeptNodeVO parent = nodes.get(node.parentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.children().add(node);
            }
        }
        return roots;
    }

    @Transactional
    public DeptNodeVO create(DeptRequest request) {
        String name = requireName(request.deptName());
        Long parentId = request.parentId() == null ? 0L : request.parentId();
        validateParent(parentId, null);
        ensureUniqueName(parentId, name, null);
        SysDept dept = new SysDept();
        dept.setParentId(parentId);
        dept.setDeptName(name);
        dept.setSort(request.sort() == null ? 0 : request.sort());
        deptMapper.insert(dept);
        return DeptNodeVO.of(dept);
    }

    @Transactional
    public void update(Long id, DeptRequest request) {
        SysDept dept = require(id);
        String name = requireName(request.deptName());
        Long parentId = request.parentId() == null ? 0L : request.parentId();
        if (parentId.equals(id)) {
            throw new BusinessException("父级不能是自身或子级");
        }
        validateParent(parentId, id);
        ensureUniqueName(parentId, name, id);
        dept.setParentId(parentId);
        dept.setDeptName(name);
        dept.setSort(request.sort() == null ? 0 : request.sort());
        deptMapper.updateById(dept);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        if (deptMapper.countChildren(id) > 0) {
            throw new BusinessException("存在子部门，无法删除");
        }
        if (deptMapper.countUsers(id) > 0) {
            throw new BusinessException("部门下存在用户，无法删除");
        }
        deptMapper.deleteById(id);
    }

    public SysDept require(Long id) {
        SysDept dept = id == null ? null : deptMapper.selectById(id);
        if (dept == null) {
            throw new BusinessException("部门不存在");
        }
        return dept;
    }

    private void validateParent(Long parentId, Long currentId) {
        if (parentId == null || parentId == 0) {
            return;
        }
        SysDept parent = deptMapper.selectById(parentId);
        if (parent == null) {
            throw new BusinessException("父级部门不存在");
        }
        if (currentId != null && isDescendant(parentId, currentId)) {
            throw new BusinessException("父级不能是自身或子级");
        }
    }

    private boolean isDescendant(Long candidateParentId, Long currentId) {
        Long cursor = candidateParentId;
        int guard = 0;
        while (cursor != null && cursor != 0 && guard++ < 100) {
            if (cursor.equals(currentId)) {
                return true;
            }
            SysDept dept = deptMapper.selectById(cursor);
            if (dept == null) {
                return false;
            }
            cursor = dept.getParentId();
        }
        return false;
    }

    private void ensureUniqueName(Long parentId, String name, Long excludeId) {
        Long count = deptMapper.selectCount(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getParentId, parentId)
                .eq(SysDept::getDeptName, name)
                .ne(excludeId != null, SysDept::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException("同一父级下部门名称已存在");
        }
    }

    private String requireName(String name) {
        String value = name == null ? null : name.trim();
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("部门名称不能为空");
        }
        return value;
    }
}
