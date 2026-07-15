package com.cupk.codelearn.module.permission.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.permission.entity.SysPermission;
import com.cupk.codelearn.module.permission.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限数据控制器（供角色分配权限使用）
 */
@Tag(name = "权限数据")
@RestController
@RequestMapping("/permission")
@RequiredArgsConstructor
// 允许有 role:list 权限的用户访问，或者有 user:list 权限的用户访问（用于用户管理页面判断角色类型）
@PreAuthorize("hasAuthority('role:list') or hasAuthority('user:list')")
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "查询所有权限")
    @GetMapping
    public R<List<SysPermission>> list() {
        return R.ok(permissionService.list());
    }

    @Operation(summary = "获取权限树")
    @GetMapping("/tree")
    public R<List<SysPermission>> tree() {
        return R.ok(permissionService.tree());
    }
}
