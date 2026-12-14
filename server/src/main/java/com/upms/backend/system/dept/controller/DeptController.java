package com.upms.backend.system.dept.controller;

import com.upms.backend.common.api.Result;
import com.upms.backend.common.security.RequiresPerm;
import com.upms.backend.system.dept.dto.DeptRequest;
import com.upms.backend.system.dept.service.DeptService;
import com.upms.backend.system.dept.vo.DeptNodeVO;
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
@RequestMapping("/system/dept")
public class DeptController {

    private final DeptService deptService;

    public DeptController(DeptService deptService) {
        this.deptService = deptService;
    }

    @GetMapping("/tree")
    @RequiresPerm("system:dept:list")
    public Result<List<DeptNodeVO>> tree() {
        return Result.success(deptService.tree());
    }

    @PostMapping
    @RequiresPerm("system:dept:add")
    public Result<DeptNodeVO> create(@Valid @RequestBody DeptRequest request) {
        return Result.success(deptService.create(request));
    }

    @PutMapping("/{id}")
    @RequiresPerm("system:dept:edit")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DeptRequest request) {
        deptService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("system:dept:remove")
    public Result<Void> delete(@PathVariable Long id) {
        deptService.delete(id);
        return Result.success();
    }
}
