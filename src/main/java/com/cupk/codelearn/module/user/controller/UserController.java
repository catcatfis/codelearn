package com.cupk.codelearn.module.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.permission.mapper.SysPermissionMapper;
import com.cupk.codelearn.module.role.service.RoleService;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import com.cupk.codelearn.module.user.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理控制器（管理端CRUD）
 */
@Tag(name = "用户管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final SysUserService sysUserService;
    private final SysUserMapper sysUserMapper;
    private final RoleService roleService;
    private final SysPermissionMapper permissionMapper;

    @Operation(summary = "分页查询用户")
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('user:list')")
    public R<Page<SysUser>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer userType) {
        return R.ok(sysUserService.pageUsers(page, size, keyword, userType));
    }

    @Operation(summary = "根据ID查询用户")
    @GetMapping("/{id:[0-9]+}")
    @PreAuthorize("hasAuthority('user:list')")
    public R<SysUser> getById(@PathVariable Long id) {
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return R.error("用户不存在");
        }
        user.setPassword(null); // 不返回密码
        return R.ok(user);
    }

    @Operation(summary = "新增用户")
    @PostMapping
    @LogOperation(module = "用户管理", operation = "ADD", description = "新增用户")
    @PreAuthorize("hasAuthority('user:add')")
    public R<SysUser> add(@RequestBody SysUser user, @RequestParam(required = false) Long roleId) {
        // 教师只能新增学生类型，且只能分配学生类角色（不能分配管理类角色）
        if (isCurrentTeacher()) {
            user.setUserType(3);
            
            // 如果未指定角色，默认为学生角色
            if (roleId == null) {
                roleId = 3L;
            }
            
            // 检查该角色是否为管理类角色（通过权限判断，而非角色编码）
            if (!canTeacherAssignRole(roleId)) {
                com.cupk.codelearn.module.role.entity.SysRole role = roleService.getById(roleId);
                throw new com.cupk.codelearn.common.exception.BusinessException(
                    "教师不能分配管理类角色：" + (role != null ? role.getRoleName() : "未知角色")
                );
            }
        }
        SysUser result = sysUserService.addUser(user, roleId);
        result.setPassword(null);
        return R.ok("新增成功", result);
    }

    @Operation(summary = "更新用户")
    @PutMapping("/{id}")
    @LogOperation(module = "用户管理", operation = "UPDATE", description = "更新用户")
    @PreAuthorize("isAuthenticated()")
    public R<SysUser> update(@PathVariable Long id, @RequestBody SysUser user,
                              @RequestParam(required = false) Long roleId) {
        user.setId(id);
        Long currentUserId = getCurrentUserId();
        boolean hasUserEdit = getCurrentUserAuthorities().contains("user:edit");

        // 没有 user:edit 权限的用户只能修改自己的资料
        if (!hasUserEdit && !id.equals(currentUserId)) {
            throw new com.cupk.codelearn.common.exception.BusinessException("您只能修改自己的资料");
        }

        // 教师只能编辑学生，且不能修改 userType（保持为3），也不能分配管理类角色
        // 例外：教师编辑自己的资料不受此限制
        if (isCurrentTeacher() && !id.equals(currentUserId)) {
            SysUser existUser = sysUserService.getById(id);
            if (existUser == null || existUser.getUserType() != 3) {
                throw new com.cupk.codelearn.common.exception.BusinessException("教师只能编辑学生用户");
            }
            // 教师编辑学生时，不允许修改 userType，必须保持为学生
            user.setUserType(3);
            
            // 如果指定了新的角色，检查是否为管理类角色（通过权限判断）
            if (roleId != null && !canTeacherAssignRole(roleId)) {
                com.cupk.codelearn.module.role.entity.SysRole role = roleService.getById(roleId);
                throw new com.cupk.codelearn.common.exception.BusinessException(
                    "教师不能将学生改为管理类角色：" + (role != null ? role.getRoleName() : "未知角色")
                );
            }
        }
        SysUser result = sysUserService.updateUser(user, roleId);
        result.setPassword(null);
        return R.ok("更新成功", result);
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    @LogOperation(module = "用户管理", operation = "DELETE", description = "删除用户")
    @PreAuthorize("hasAuthority('user:delete')")
    public R<Void> delete(@PathVariable Long id) {
        sysUserService.deleteUser(id);
        return R.ok();
    }

    @Operation(summary = "重置密码")
    @PutMapping("/{id}/reset-password")
    @LogOperation(module = "用户管理", operation = "RESET", description = "重置密码")
    @PreAuthorize("hasAuthority('user:edit')")
    public R<Void> resetPassword(@PathVariable Long id) {
        sysUserService.resetPassword(id);
        return R.ok();
    }

    @Operation(summary = "获取当前用户权限编码列表")
    @GetMapping("/permissions")
    @PreAuthorize("isAuthenticated()")
    public R<List<String>> getCurrentUserPermissions() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        List<String> permissions = authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .filter(auth -> !auth.startsWith("ROLE_"))
                .collect(Collectors.toList());
        return R.ok(permissions);
    }

    /**
     * 获取当前用户的权限编码集合
     */
    private java.util.Set<String> getCurrentUserAuthorities() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .filter(auth -> !auth.startsWith("ROLE_"))
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * 判断当前用户是否是教师
     */
    private boolean isCurrentTeacher() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .eq(SysUser::getDeleted, 0));
        return user != null && user.getUserType() == 2;
    }

    /**
     * 从 SecurityContext 中获取当前登录用户的 ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .eq(SysUser::getDeleted, 0));
        if (user == null) {
            throw new RuntimeException("当前登录用户不存在");
        }
        return user.getId();
    }

    /**
     * 判断教师是否可以分配某个角色
     * 通过角色的权限来判断，而非角色编码
     * 如果角色拥有"角色管理类权限"，则教师不能分配（因为可以创建高权限账号）
     * 注意："用户管理"权限不被视为管理类权限，因为这是业务功能
     */
    private boolean canTeacherAssignRole(Long roleId) {
        if (roleId == null) {
            return true; // 未指定角色，默认允许
        }
        
        // 查询该角色的所有权限
        java.util.List<Long> permIds = roleService.getPermissionIds(roleId);
        if (permIds == null || permIds.isEmpty()) {
            return true; // 没有权限的角色，允许分配
        }
        
        // 定义管理类权限列表（只有角色管理权限被视为管理类）
        // 用户管理权限（user:*）不被视为管理类，因为这是业务功能
        java.util.Set<String> managementPermissions = new java.util.HashSet<>(java.util.Arrays.asList(
            "role:list",      // 角色管理
            "role:add",       // 新增角色
            "role:edit",      // 编辑角色
            "role:delete"     // 删除角色
        ));
        
        // 查询所有权限信息
        java.util.List<com.cupk.codelearn.module.permission.entity.SysPermission> allPerms = 
            permissionMapper.selectByIds(permIds);
        
        // 检查该角色是否拥有任何管理类权限
        for (com.cupk.codelearn.module.permission.entity.SysPermission perm : allPerms) {
            if (managementPermissions.contains(perm.getPermCode())) {
                return false; // 拥有角色管理权限，教师不能分配
            }
        }
        
        return true; // 没有角色管理权限，教师可以分配
    }
}
