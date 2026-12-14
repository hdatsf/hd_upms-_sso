package com.upms.backend.system.permission.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.common.security.AuthContextHolder;
import com.upms.backend.system.menu.entity.SysMenu;
import com.upms.backend.system.menu.mapper.MenuMapper;
import com.upms.backend.system.permission.dto.PermissionPageQuery;
import com.upms.backend.system.permission.dto.PermissionRequest;
import com.upms.backend.system.permission.entity.SysPermission;
import com.upms.backend.system.permission.mapper.PermissionMapper;
import com.upms.backend.system.permission.vo.MenuOptionVO;
import com.upms.backend.system.permission.vo.PermissionOptionVO;
import com.upms.backend.system.permission.vo.PermissionVO;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PermissionService {

    private final PermissionMapper permissionMapper;
    private final MenuMapper menuMapper;
    private final RelationMapper relationMapper;

    public PermissionService(PermissionMapper permissionMapper,
                             MenuMapper menuMapper,
                             RelationMapper relationMapper) {
        this.permissionMapper = permissionMapper;
        this.menuMapper = menuMapper;
        this.relationMapper = relationMapper;
    }

    public PageResult<PermissionVO> page(PermissionPageQuery query) {
        var wrapper = Wrappers.<SysPermission>lambdaQuery()
                .like(StringUtils.hasText(query.getCode()), SysPermission::getCode,
                        query.getCode() == null ? null : query.getCode().trim())
                .like(StringUtils.hasText(query.getName()), SysPermission::getName,
                        query.getName() == null ? null : query.getName().trim())
                .eq(query.getMenuId() != null, SysPermission::getMenuId, query.getMenuId())
                .orderByDesc(SysPermission::getId);
        Page<SysPermission> page = permissionMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        Map<Long, String> menuNames = menuNames(page.getRecords().stream()
                .map(SysPermission::getMenuId).filter(Objects::nonNull).collect(Collectors.toSet()));
        List<PermissionVO> records = page.getRecords().stream()
                .map(permission -> toVO(permission, menuNames.get(permission.getMenuId())))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getSize(), page.getCurrent());
    }

    public List<PermissionOptionVO> list(Long menuId) {
        return permissionMapper.selectList(Wrappers.<SysPermission>lambdaQuery()
                        .eq(menuId != null, SysPermission::getMenuId, menuId)
                        .orderByAsc(SysPermission::getCode))
                .stream()
                .map(permission -> new PermissionOptionVO(permission.getId(), permission.getCode(),
                        permission.getName(), permission.getMenuId()))
                .toList();
    }

    public List<MenuOptionVO> menuOptions() {
        return menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                        .eq(SysMenu::getMenuType, "C")
                        .orderByAsc(SysMenu::getSort)
                        .orderByAsc(SysMenu::getId))
                .stream()
                .map(menu -> new MenuOptionVO(menu.getId(), menu.getMenuName(), menu.getParentId()))
                .toList();
    }

    @Transactional
    public PermissionVO create(PermissionRequest request) {
        String code = requireCode(request.code());
        if (permissionMapper.countByCodeIncludeDeleted(code) > 0) {
            throw new BusinessException("权限码已存在");
        }
        SysMenu menu = validateMenu(request.menuId());
        SysPermission permission = new SysPermission();
        permission.setCode(code);
        permission.setName(requireName(request.name()));
        permission.setMenuId(menu == null ? null : menu.getId());
        permission.setRemark(trimToNull(request.remark()));
        permissionMapper.insert(permission);
        return toVO(permission, menu == null ? null : menu.getMenuName());
    }

    @Transactional
    public void update(Long id, PermissionRequest request) {
        SysPermission permission = require(id);
        String code = requireCode(request.code());
        if (!code.equals(permission.getCode()) && permissionMapper.countByCodeIncludeDeleted(code) > 0) {
            throw new BusinessException("权限码已存在");
        }
        SysMenu menu = validateMenu(request.menuId());
        permission.setCode(code);
        permission.setName(requireName(request.name()));
        permission.setMenuId(menu == null ? null : menu.getId());
        permission.setRemark(trimToNull(request.remark()));
        permissionMapper.updateById(permission);
    }

    @Transactional
    public void delete(Long id) {
        SysPermission permission = require(id);
        if (relationMapper.countActiveRolesByPermission(id) > 0) {
            throw new BusinessException("该权限码已绑定角色，无法删除");
        }
        if (permissionMapper.countFMenusByPerm(permission.getCode()) > 0) {
            throw new BusinessException("该权限码被菜单引用，无法删除");
        }
        Long operator = AuthContextHolder.userIdOrZero();
        permissionMapper.deleteById(id);
        relationMapper.deactivateRolePermissionsByPermission(id, operator);
    }

    public SysPermission require(Long id) {
        SysPermission permission = id == null ? null : permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException("权限码不存在");
        }
        return permission;
    }

    private SysMenu validateMenu(Long menuId) {
        if (menuId == null) {
            return null;
        }
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null || !"C".equals(menu.getMenuType())) {
            throw new BusinessException("所属菜单必须是未删除的菜单");
        }
        return menu;
    }

    private String requireCode(String code) {
        String value = code == null ? null : code.trim();
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("权限码不能为空");
        }
        if (value.chars().anyMatch(Character::isWhitespace)) {
            throw new BusinessException("权限码不能包含空白字符");
        }
        return value;
    }

    private String requireName(String name) {
        String value = name == null ? null : name.trim();
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("权限名称不能为空");
        }
        return value;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Map<Long, String> menuNames(java.util.Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return menuMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysMenu::getId, SysMenu::getMenuName, (a, b) -> a));
    }

    private PermissionVO toVO(SysPermission permission, String menuName) {
        return new PermissionVO(permission.getId(), permission.getCode(), permission.getName(),
                permission.getMenuId(), menuName, permission.getRemark(),
                permission.getCreateTime(), permission.getUpdateTime());
    }
}
