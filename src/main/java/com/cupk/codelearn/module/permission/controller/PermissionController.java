package com.cupk.codelearn.module.permission.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.permission.entity.SysPermission;
import com.cupk.codelearn.module.permission.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 权限管理控制器
 */
@Tag(name = "权限管理")
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "获取权限树")
    @GetMapping("/tree")
    public R<List<SysPermission>> tree() {
        return R.ok(permissionService.tree());
    }

    @Operation(summary = "查询所有权限")
    @GetMapping
    public R<List<SysPermission>> list() {
        return R.ok(permissionService.list());
    }
}
