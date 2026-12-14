package com.upms.backend.system.menu.vo;

import com.upms.backend.system.menu.entity.SysMenu;

import java.util.ArrayList;
import java.util.List;

public record MenuNodeVO(
        Long id,
        Long parentId,
        String menuName,
        String menuType,
        String path,
        String component,
        String perms,
        String icon,
        Integer sort,
        List<MenuNodeVO> children) {

    public static MenuNodeVO of(SysMenu menu) {
        return new MenuNodeVO(
                menu.getId(),
                menu.getParentId(),
                menu.getMenuName(),
                menu.getMenuType(),
                menu.getPath(),
                menu.getComponent(),
                menu.getPerms(),
                menu.getIcon(),
                menu.getSort(),
                new ArrayList<>());
    }
}
