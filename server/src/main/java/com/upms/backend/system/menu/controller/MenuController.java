package com.upms.backend.system.menu.controller;

import com.upms.backend.common.api.Result;
import com.upms.backend.common.security.RequiresPerm;
import com.upms.backend.system.menu.dto.MenuRequest;
import com.upms.backend.system.menu.service.MenuService;
import com.upms.backend.system.menu.vo.MenuNodeVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/system/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/tree")
    @RequiresPerm("system:menu:list")
    public Result<List<MenuNodeVO>> tree() {
        return Result.success(menuService.tree());
    }

    @PostMapping
    @RequiresPerm("system:menu:add")
    public Result<MenuNodeVO> create(@Valid @RequestBody MenuRequest request) {
        return Result.success(menuService.create(request));
    }

    @PutMapping("/{id}")
    @RequiresPerm("system:menu:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MenuRequest request) {
        menuService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("system:menu:remove")
    public Result<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return Result.success();
    }
}
