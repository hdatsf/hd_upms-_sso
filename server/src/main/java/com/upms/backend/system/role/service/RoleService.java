package com.upms.backend.system.role.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.common.security.AuthContextHolder;
import com.upms.backend.system.menu.entity.SysMenu;
import com.upms.backend.system.menu.mapper.MenuMapper;
import com.upms.backend.system.permission.mapper.PermissionMapper;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import com.upms.backend.system.role.dto.RoleCreateRequest;
import com.upms.backend.system.role.dto.RolePageQuery;
import com.upms.backend.system.role.dto.RoleUpdateRequest;
import com.upms.backend.system.role.entity.SysRole;
import com.upms.backend.system.role.mapper.RoleMapper;
import com.upms.backend.system.role.vo.RoleOptionVO;
import com.upms.backend.system.role.vo.RoleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoleService {

    /** 初始化数据中的内置超级管理员角色，禁止停用/删除/改编码，避免系统锁死。 */
    private static final String BUILTIN_ROLE_CODE = "SUPER_ADMIN";

    private final RoleMapper roleMapper;
    private final MenuMapper menuMapper;
    private final PermissionMapper permissionMapper;
    private final RelationMapper relationMapper;

    public RoleService(RoleMapper roleMapper,
                       MenuMapper menuMapper,
                       PermissionMapper permissionMapper,
                       RelationMapper relationMapper) {
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.permissionMapper = permissionMapper;
        this.relationMapper = relationMapper;
    }

    public PageResult<RoleVO> page(RolePageQuery query) {
        var wrapper = Wrappers.<SysRole>lambdaQuery()
                .like(StringUtils.hasText(query.getRoleName()), SysRole::getRoleName,
                        query.getRoleName() == null ? null : query.getRoleName().trim())
                .like(StringUtils.hasText(query.getRoleCode()), SysRole::getRoleCode,
                        query.getRoleCode() == null ? null : query.getRoleCode().trim())
                .eq(query.getStatus() != null, SysRole::getStatus, query.getStatus())
                .orderByDesc(SysRole::getId);
        Page<SysRole> page = roleMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<RoleVO> records = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotal(), page.getSize(), page.getCurrent());
    }

    public List<RoleOptionVO> list() {
        return roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId)).stream()
                .map(role -> new RoleOptionVO(role.getId(), role.getRoleName(), role.getRoleCode(), role.getStatus()))
                .toList();
    }

    @Transactional
    public RoleVO create(RoleCreateRequest request) {
        String roleCode = request.roleCode().trim();
        if (roleMapper.countByCodeIncludeDeleted(roleCode) > 0) {
            throw new BusinessException("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setRoleName(requireName(request.roleName()));
        role.setRoleCode(roleCode);
        role.setStatus(request.status() == null ? 1 : request.status());
        role.setRemark(trimToNull(request.remark()));
        roleMapper.insert(role);
        return toVO(role);
    }

    @Transactional
    public void update(Long id, RoleUpdateRequest request) {
        SysRole role = require(id);
        String roleCode = request.roleCode().trim();
        if (BUILTIN_ROLE_CODE.equals(role.getRoleCode()) && !BUILTIN_ROLE_CODE.equals(roleCode)) {
            throw new BusinessException("内置超级管理员角色编码不可修改");
        }
        if (!roleCode.equals(role.getRoleCode()) && roleMapper.countByCodeIncludeDeleted(roleCode) > 0) {
            throw new BusinessException("角色编码已存在");
        }
        if (request.status() != null && request.status() == 0 && BUILTIN_ROLE_CODE.equals(role.getRoleCode())) {
            throw new BusinessException("内置超级管理员角色不允许停用");
        }
        role.setRoleName(requireName(request.roleName()));
        role.setRoleCode(roleCode);
        role.setStatus(request.status());
        role.setRemark(trimToNull(request.remark()));
        roleMapper.updateById(role);
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = require(id);
        lockRole(id);
        if (BUILTIN_ROLE_CODE.equals(role.getRoleCode())) {
            throw new BusinessException("内置超级管理员角色不允许删除");
        }
        if (relationMapper.countActiveUsersByRole(id) > 0) {
            throw new BusinessException("该角色已分配给用户，无法删除");
        }
        Long operator = AuthContextHolder.userIdOrZero();
        roleMapper.deleteById(id);
        relationMapper.deactivateRoleMenus(id, operator);
        relationMapper.deactivateRolePermissions(id, operator);
        relationMapper.deactivateUserRolesByRole(id, operator);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        SysRole existing = require(id);
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值必须为0或1");
        }
        if (status == 0 && BUILTIN_ROLE_CODE.equals(existing.getRoleCode())) {
            throw new BusinessException("内置超级管理员角色不允许停用");
        }
        SysRole role = new SysRole();
        role.setId(id);
        role.setStatus(status);
        roleMapper.updateById(role);
    }

    public List<Long> menuIds(Long id) {
        require(id);
        return relationMapper.selectMenuIdsByRole(id);
    }

    @Transactional
    public void assignMenus(Long id, List<Long> menuIds) {
        require(id);
        // 串行化同一角色的并发授权，避免“全删再插”在关联表唯一索引上死锁。
        lockRole(id);
        if (menuIds == null) {
            throw new BusinessException("menuIds 不能为空");
        }
        Set<Long> expanded = new LinkedHashSet<>();
        for (Long menuId : new LinkedHashSet<>(menuIds)) {
            if (menuId == null) {
                throw new BusinessException("菜单不存在或已删除");
            }
            SysMenu menu = menuMapper.selectById(menuId);
            if (menu == null) {
                throw new BusinessException("菜单不存在或已删除");
            }
            if ("F".equals(menu.getMenuType())) {
                throw new BusinessException("分配菜单不允许包含按钮节点");
            }
            addAncestors(menu, expanded);
        }
        Long operator = AuthContextHolder.userIdOrZero();
        relationMapper.deactivateRoleMenus(id, operator);
        for (Long menuId : expanded) {
            if (relationMapper.restoreRoleMenu(id, menuId, operator) == 0) {
                relationMapper.insertRoleMenu(id, menuId, operator);
            }
        }
    }

    public List<Long> permissionIds(Long id) {
        require(id);
        return relationMapper.selectPermissionIdsByRole(id);
    }

    @Transactional
    public void assignPermissions(Long id, List<Long> permissionIds) {
        require(id);
        // 串行化同一角色的并发授权，避免“全删再插”在关联表唯一索引上死锁。
        lockRole(id);
        if (permissionIds == null) {
            throw new BusinessException("permissionIds 不能为空");
        }
        Set<Long> target = new LinkedHashSet<>(permissionIds);
        for (Long permissionId : target) {
            if (permissionId == null || permissionMapper.selectById(permissionId) == null) {
                throw new BusinessException("权限码不存在或已删除");
            }
        }
        Long operator = AuthContextHolder.userIdOrZero();
        relationMapper.deactivateRolePermissions(id, operator);
        for (Long permissionId : target) {
            if (relationMapper.restoreRolePermission(id, permissionId, operator) == 0) {
                relationMapper.insertRolePermission(id, permissionId, operator);
            }
        }
    }

    public SysRole require(Long id) {
        SysRole role = id == null ? null : roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        return role;
    }

    /** 锁定角色行，若在加锁前角色已被并发删除则按“角色不存在”处理。 */
    private void lockRole(Long id) {
        if (relationMapper.lockRole(id) == null) {
            throw new BusinessException("角色不存在");
        }
    }

    private void addAncestors(SysMenu menu, Set<Long> expanded) {
        Long cursor = menu.getId();
        int guard = 0;
        while (cursor != null && cursor != 0 && guard++ < 100) {
            if (!expanded.add(cursor)) {
                break;
            }
            SysMenu current = menuMapper.selectById(cursor);
            if (current == null) {
                throw new BusinessException("菜单不存在或已删除");
            }
            cursor = current.getParentId();
        }
    }

    private String requireName(String name) {
        String value = name == null ? null : name.trim();
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("角色名称不能为空");
        }
        return value;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private RoleVO toVO(SysRole role) {
        return new RoleVO(role.getId(), role.getRoleName(), role.getRoleCode(), role.getStatus(),
                role.getRemark(), role.getCreateTime(), role.getUpdateTime());
    }
}
