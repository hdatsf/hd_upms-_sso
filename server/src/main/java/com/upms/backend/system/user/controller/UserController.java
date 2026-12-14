package com.upms.backend.system.user.controller;

import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.api.Result;
import com.upms.backend.common.api.StatusRequest;
import com.upms.backend.common.security.RequiresPerm;
import com.upms.backend.system.user.dto.UserCreateRequest;
import com.upms.backend.system.user.dto.UserPageQuery;
import com.upms.backend.system.user.dto.UserRoleAssignRequest;
import com.upms.backend.system.user.dto.UserUpdateRequest;
import com.upms.backend.system.user.service.UserService;
import com.upms.backend.system.user.vo.UserVO;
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
@RequestMapping("/system/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/page")
    @RequiresPerm("system:user:list")
    public Result<PageResult<UserVO>> page(@Valid UserPageQuery query) {
        return Result.success(userService.page(query));
    }

    @GetMapping("/{id}")
    @RequiresPerm("system:user:list")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.success(userService.detail(id));
    }

    @PostMapping
    @RequiresPerm("system:user:add")
    public Result<UserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.success(userService.create(request));
    }

    @PutMapping("/{id}")
    @RequiresPerm("system:user:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        userService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("system:user:remove")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("system:user:status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        userService.updateStatus(id, request.status());
        return Result.success();
    }

    @PutMapping("/{id}/password/reset")
    @RequiresPerm("system:user:reset")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.success();
    }

    @GetMapping("/{id}/roles")
    @RequiresPerm("system:user:list")
    public Result<List<Long>> roleIds(@PathVariable Long id) {
        return Result.success(userService.roleIds(id));
    }

    @PutMapping("/{id}/roles")
    @RequiresPerm("system:user:assign")
    public Result<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody UserRoleAssignRequest request) {
        userService.assignRoles(id, request.roleIds());
        return Result.success();
    }
}
