package com.upms.backend.system.menu.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.common.security.AuthContextHolder;
import com.upms.backend.system.menu.dto.MenuRequest;
import com.upms.backend.system.menu.entity.SysMenu;
import com.upms.backend.system.menu.mapper.MenuMapper;
import com.upms.backend.system.menu.vo.MenuNodeVO;
import com.upms.backend.system.permission.entity.SysPermission;
import com.upms.backend.system.permission.mapper.PermissionMapper;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MenuService {

    private final MenuMapper menuMapper;
    private final PermissionMapper permissionMapper;
    private final RelationMapper relationMapper;

    public MenuService(MenuMapper menuMapper, PermissionMapper permissionMapper, RelationMapper relationMapper) {
        this.menuMapper = menuMapper;
        this.permissionMapper = permissionMapper;
        this.relationMapper = relationMapper;
    }

    public List<MenuNodeVO> tree() {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        return buildTree(menus, true);
    }

    /**
     * 当前用户授权菜单：M/C 来自 role_menu，F 来自 role_permission 且父 C 已授权；
     * 若 C 的祖先 M 缺失则自动补齐。
     */
    public List<MenuNodeVO> userMenuTree(Long userId) {
        List<SysMenu> authorized = new ArrayList<>(menuMapper.selectAuthorizedMenus(userId));
        Map<Long, SysMenu> byId = new LinkedHashMap<>();
        for (SysMenu menu : authorized) {
            byId.put(menu.getId(), menu);
        }
        for (SysMenu menu : authorized) {
            Long parentId = menu.getParentId();
            while (parentId != null && parentId != 0 && !byId.containsKey(parentId)) {
                SysMenu parent = menuMapper.selectById(parentId);
                if (parent == null || parent.getDeleted() != null && parent.getDeleted() == 1) {
                    break;
                }
                byId.put(parent.getId(), parent);
                parentId = parent.getParentId();
            }
        }

        Map<Long, MenuNodeVO> nodes = new LinkedHashMap<>();
        byId.values().stream()
                .sorted((a, b) -> {
                    int sort = Integer.compare(a.getSort() == null ? 0 : a.getSort(), b.getSort() == null ? 0 : b.getSort());
                    return sort != 0 ? sort : Long.compare(a.getId(), b.getId());
                })
                .forEach(menu -> nodes.put(menu.getId(), MenuNodeVO.of(menu)));

        for (SysMenu button : menuMapper.selectAuthorizedButtons(userId)) {
            if (nodes.containsKey(button.getParentId())) {
                nodes.put(button.getId(), MenuNodeVO.of(button));
            }
        }

        List<MenuNodeVO> roots = new ArrayList<>();
        for (MenuNodeVO node : nodes.values()) {
            MenuNodeVO parent = nodes.get(node.parentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.children().add(node);
            }
        }
        return roots;
    }

    @Transactional
    public MenuNodeVO create(MenuRequest request) {
        validate(request, null);
        SysMenu menu = new SysMenu();
        apply(menu, request);
        menuMapper.insert(menu);
        return MenuNodeVO.of(menu);
    }

    @Transactional
    public void update(Long id, MenuRequest request) {
        SysMenu existing = require(id);
        validate(request, id);
        apply(existing, request);
        menuMapper.updateById(existing);
    }

    @Transactional
    public void delete(Long id) {
        SysMenu existing = require(id);
        if (menuMapper.countChildren(id) > 0) {
            throw new BusinessException("存在子节点，无法删除");
        }
        if (!"F".equals(existing.getMenuType())) {
            Long permissionCount = permissionMapper.selectCount(Wrappers.<SysPermission>lambdaQuery()
                    .eq(SysPermission::getMenuId, id));
            if (permissionCount != null && permissionCount > 0) {
                throw new BusinessException("该菜单下存在权限码，无法删除");
            }
        }
        menuMapper.deleteById(id);
        // 同步清理角色-菜单关联，避免角色菜单回显出现已删除 id 导致保存 400。
        relationMapper.deactivateRoleMenusByMenu(id, AuthContextHolder.userIdOrZero());
    }

    public SysMenu require(Long id) {
        SysMenu menu = id == null ? null : menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }
        return menu;
    }

    public List<MenuNodeVO> buildTree(List<SysMenu> menus, boolean includeOrphans) {
        Map<Long, MenuNodeVO> nodes = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            nodes.put(menu.getId(), MenuNodeVO.of(menu));
        }
        List<MenuNodeVO> roots = new ArrayList<>();
        for (MenuNodeVO node : nodes.values()) {
            MenuNodeVO parent = nodes.get(node.parentId());
            if (parent == null) {
                if (includeOrphans || Long.valueOf(0L).equals(node.parentId())) {
                    roots.add(node);
                }
            } else {
                parent.children().add(node);
            }
        }
        return roots;
    }

    private void validate(MenuRequest request, Long currentId) {
        String type = request.menuType();
        Long parentId = request.parentId() == null ? 0L : request.parentId();
        if (currentId != null && parentId.equals(currentId)) {
            throw new BusinessException("父级不能是自身或子级");
        }
        if (currentId != null && parentId != 0 && isDescendant(parentId, currentId)) {
            throw new BusinessException("父级不能是自身或子级");
        }

        SysMenu parent = null;
        if (parentId != 0) {
            parent = menuMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException("父级菜单不存在");
            }
        }

        if ("M".equals(type)) {
            if (parent != null && !"M".equals(parent.getMenuType())) {
                throw new BusinessException("目录的父级必须为根或目录");
            }
            requirePath(request.path());
            if (StringUtils.hasText(request.component())) {
                throw new BusinessException("目录不应设置组件路径");
            }
        } else if ("C".equals(type)) {
            if (parent == null || !"M".equals(parent.getMenuType())) {
                throw new BusinessException("菜单的父级必须为目录");
            }
            requirePath(request.path());
            requireComponent(request.component());
        } else {
            if (parent == null || !"C".equals(parent.getMenuType())) {
                throw new BusinessException("按钮的父级必须为菜单");
            }
            if (!StringUtils.hasText(request.perms())) {
                throw new BusinessException("按钮权限码不能为空");
            }
            SysPermission permission = permissionMapper.selectOne(Wrappers.<SysPermission>lambdaQuery()
                    .eq(SysPermission::getCode, request.perms()));
            if (permission == null || !parentId.equals(permission.getMenuId())) {
                throw new BusinessException("权限码不存在或不属于父级菜单");
            }
        }

        if (currentId != null) {
            validateChildren(currentId, type);
        }
    }

    private void validateChildren(Long currentId, String newType) {
        List<SysMenu> children = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getParentId, currentId));
        if (children.isEmpty()) {
            return;
        }
        if ("F".equals(newType)) {
            throw new BusinessException("按钮不能包含子节点");
        }
        for (SysMenu child : children) {
            if ("M".equals(newType) && "F".equals(child.getMenuType())) {
                throw new BusinessException("目录下不能存在按钮节点");
            }
            if ("C".equals(newType) && !"F".equals(child.getMenuType())) {
                throw new BusinessException("菜单下只能存在按钮节点");
            }
        }
    }

    private boolean isDescendant(Long candidateParentId, Long currentId) {
        Long cursor = candidateParentId;
        int guard = 0;
        while (cursor != null && cursor != 0 && guard++ < 100) {
            if (cursor.equals(currentId)) {
                return true;
            }
            SysMenu menu = menuMapper.selectById(cursor);
            if (menu == null) {
                return false;
            }
            cursor = menu.getParentId();
        }
        return false;
    }

    private void requirePath(String path) {
        if (!StringUtils.hasText(path) || !path.startsWith("/") || path.length() > 200) {
            throw new BusinessException("路由地址必须以/开头");
        }
    }

    private void requireComponent(String component) {
        if (!StringUtils.hasText(component)
                || component.startsWith("/")
                || component.contains("..")
                || component.length() > 200) {
            throw new BusinessException("组件路径格式不正确");
        }
    }

    private void apply(SysMenu menu, MenuRequest request) {
        menu.setParentId(request.parentId() == null ? 0L : request.parentId());
        menu.setMenuName(request.menuName().trim());
        menu.setMenuType(request.menuType());
        menu.setIcon(trimToNull(request.icon()));
        menu.setSort(request.sort() == null ? 0 : request.sort());
        if ("F".equals(request.menuType())) {
            menu.setPath(null);
            menu.setComponent(null);
            menu.setPerms(request.perms());
        } else {
            menu.setPath(request.path());
            menu.setComponent("C".equals(request.menuType()) ? request.component() : null);
            menu.setPerms(trimToNull(request.perms()));
        }
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
