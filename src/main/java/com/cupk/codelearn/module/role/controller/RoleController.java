package com.cupk.codelearn.module.role.controller;

import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.role.entity.SysRole;
import com.cupk.codelearn.module.role.entity.SysUserRole;
import com.cupk.codelearn.module.role.mapper.SysUserRoleMapper;
import com.cupk.codelearn.module.role.service.RoleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理控制器
 */
@Tag(name = "角色管理")
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;
    private final SysUserRoleMapper sysUserRoleMapper;

    @Operation(summary = "查询所有角色")
    @GetMapping
    // 允许有 role:list 权限的用户访问，或者有 user:list 权限的用户访问（用于用户管理页面加载角色下拉框）
    @PreAuthorize("hasAuthority('role:list') or hasAuthority('user:list')")
    public R<List<SysRole>> list() {
        return R.ok(roleService.list());
    }

    @Operation(summary = "新增角色")
    @PostMapping
    @LogOperation(module = "角色管理", operation = "ADD", description = "新增角色")
    @PreAuthorize("hasAuthority('role:add')")
    public R<SysRole> add(@RequestBody SysRole role) {
        return R.ok("新增成功", roleService.add(role));
    }

    @Operation(summary = "更新角色")
    @PutMapping("/{id}")
    @LogOperation(module = "角色管理", operation = "UPDATE", description = "更新角色")
    @PreAuthorize("hasAuthority('role:edit')")
    public R<SysRole> update(@PathVariable Long id, @RequestBody SysRole role) {
        return R.ok("更新成功", roleService.update(id, role));
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    @LogOperation(module = "角色管理", operation = "DELETE", description = "删除角色")
    @PreAuthorize("hasAuthority('role:delete')")
    public R<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }

    @Operation(summary = "分配权限")
    @PostMapping("/{roleId}/permissions")
    @LogOperation(module = "角色管理", operation = "ASSIGN", description = "分配权限")
    @PreAuthorize("hasAuthority('role:edit')")
    public R<Void> assignPermissions(@PathVariable Long roleId, @RequestBody List<Long> permIds) {
        SysRole role = roleService.getById(roleId);
        if (role == null) {
            return R.error("角色不存在");
        }
        if ("ROLE_ADMIN".equals(role.getRoleCode())) {
            return R.error("管理员角色拥有所有权限，无需分配");
        }
        roleService.assignPermissions(roleId, permIds);
        return R.ok();
    }

    @Operation(summary = "查询角色权限")
    @GetMapping("/{roleId}/permissions")
    // 允许有 role:list 权限的用户访问，或者有 user:list 权限的用户访问（用于用户管理页面判断角色类型）
    @PreAuthorize("hasAuthority('role:list') or hasAuthority('user:list')")
    public R<List<Long>> getPermissions(@PathVariable Long roleId) {
        return R.ok(roleService.getPermissionIds(roleId));
    }

    @Operation(summary = "查询角色下的用户")
    @GetMapping("/{roleId}/users")
    @PreAuthorize("hasAuthority('role:list')")
    public R<List<SysUserRole>> getUsers(@PathVariable Long roleId) {
        return R.ok(sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getRoleId, roleId)));
    }
}
