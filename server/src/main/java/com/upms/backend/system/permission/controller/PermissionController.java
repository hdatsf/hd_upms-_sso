package com.upms.backend.system.permission.controller;

import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.api.Result;
import com.upms.backend.common.security.RequiresPerm;
import com.upms.backend.system.permission.dto.PermissionPageQuery;
import com.upms.backend.system.permission.dto.PermissionRequest;
import com.upms.backend.system.permission.service.PermissionService;
import com.upms.backend.system.permission.vo.MenuOptionVO;
import com.upms.backend.system.permission.vo.PermissionOptionVO;
import com.upms.backend.system.permission.vo.PermissionVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/system/permission")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping("/page")
    @RequiresPerm("system:permission:list")
    public Result<PageResult<PermissionVO>> page(@Valid PermissionPageQuery query) {
        return Result.success(permissionService.page(query));
    }

    @GetMapping("/list")
    @RequiresPerm("system:permission:list")
    public Result<List<PermissionOptionVO>> list(@RequestParam(required = false) Long menuId) {
        return Result.success(permissionService.list(menuId));
    }

    @GetMapping("/menu-options")
    @RequiresPerm("system:permission:list")
    public Result<List<MenuOptionVO>> menuOptions() {
        return Result.success(permissionService.menuOptions());
    }

    @PostMapping
    @RequiresPerm("system:permission:add")
    public Result<PermissionVO> create(@Valid @RequestBody PermissionRequest request) {
        return Result.success(permissionService.create(request));
    }

    @PutMapping("/{id}")
    @RequiresPerm("system:permission:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody PermissionRequest request) {
        permissionService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("system:permission:remove")
    public Result<Void> delete(@PathVariable Long id) {
        permissionService.delete(id);
        return Result.success();
    }
}
