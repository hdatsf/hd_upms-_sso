package com.upms.backend.system.role.controller;

import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.api.Result;
import com.upms.backend.common.api.StatusRequest;
import com.upms.backend.common.security.RequiresPerm;
import com.upms.backend.system.role.dto.RoleCreateRequest;
import com.upms.backend.system.role.dto.RoleMenuAssignRequest;
import com.upms.backend.system.role.dto.RolePageQuery;
import com.upms.backend.system.role.dto.RolePermissionAssignRequest;
import com.upms.backend.system.role.dto.RoleUpdateRequest;
import com.upms.backend.system.role.service.RoleService;
import com.upms.backend.system.role.vo.RoleOptionVO;
import com.upms.backend.system.role.vo.RoleVO;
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
@RequestMapping("/system/role")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/page")
    @RequiresPerm("system:role:list")
    public Result<PageResult<RoleVO>> page(@Valid RolePageQuery query) {
        return Result.success(roleService.page(query));
    }

    @GetMapping("/list")
    @RequiresPerm("system:role:list")
    public Result<List<RoleOptionVO>> list() {
        return Result.success(roleService.list());
    }

    @PostMapping
    @RequiresPerm("system:role:add")
    public Result<RoleVO> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.success(roleService.create(request));
    }

    @PutMapping("/{id}")
    @RequiresPerm("system:role:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        roleService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("system:role:remove")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("system:role:status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        roleService.updateStatus(id, request.status());
        return Result.success();
    }

    @GetMapping("/{id}/menus")
    @RequiresPerm("system:role:list")
    public Result<List<Long>> menuIds(@PathVariable Long id) {
        return Result.success(roleService.menuIds(id));
    }

    @PutMapping("/{id}/menus")
    @RequiresPerm("system:role:assign")
    public Result<Void> assignMenus(@PathVariable Long id, @Valid @RequestBody RoleMenuAssignRequest request) {
        roleService.assignMenus(id, request.menuIds());
        return Result.success();
    }

    @GetMapping("/{id}/permissions")
    @RequiresPerm("system:role:list")
    public Result<List<Long>> permissionIds(@PathVariable Long id) {
        return Result.success(roleService.permissionIds(id));
    }

    @PutMapping("/{id}/permissions")
    @RequiresPerm("system:role:assign")
    public Result<Void> assignPermissions(@PathVariable Long id,
                                          @Valid @RequestBody RolePermissionAssignRequest request) {
        roleService.assignPermissions(id, request.permissionIds());
        return Result.success();
    }
}
