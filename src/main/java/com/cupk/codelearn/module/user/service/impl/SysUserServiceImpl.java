package com.cupk.codelearn.module.user.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.exception.BusinessException;
import com.cupk.codelearn.common.security.JwtUtils;
import com.cupk.codelearn.common.security.Md5PasswordEncoder;
import com.cupk.codelearn.module.auth.entity.LoginResponse;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import com.cupk.codelearn.module.user.service.SysUserService;
import com.cupk.codelearn.module.role.entity.SysUserRole;
import com.cupk.codelearn.module.role.mapper.SysUserRoleMapper;
import com.cupk.codelearn.module.role.service.RoleService;
import com.cupk.codelearn.module.permission.entity.SysPermission;
import com.cupk.codelearn.module.permission.mapper.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户服务实现
 */
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final JwtUtils jwtUtils;
    private final Md5PasswordEncoder passwordEncoder;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final RoleService roleService;
    private final SysPermissionMapper permissionMapper;

    @Override
    public LoginResponse login(String username, String password) {
        SysUser user = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .eq(SysUser::getDeleted, 0));

        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(403, "用户已被禁用");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        updateById(user);

        // 生成JWT
        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), Map.of(
                "userType", user.getUserType(),
                "realName", user.getRealName() == null ? "" : user.getRealName()
        ));

        return new LoginResponse(token, user.getUsername(), user.getRealName(), user.getId(), user.getUserType());
    }

    @Override
    public Page<SysUser> pageUsers(int page, int size, String keyword, Integer userType) {
        // 获取当前登录用户可管理的用户类型
        Set<Integer> manageableTypes = getManageableUserTypes();
        
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0);
        
        // 根据权限过滤可查询的用户类型
        if (!manageableTypes.isEmpty()) {
            // 有权限限制，只查询可管理的用户类型
            wrapper.in(SysUser::getUserType, manageableTypes);
        }
        
        // 如果前端指定了 userType，进一步过滤
        if (userType != null) {
            wrapper.eq(SysUser::getUserType, userType);
        }
        
        wrapper.and(keyword != null && !keyword.isEmpty(), w -> w
                        .like(SysUser::getUsername, keyword)
                        .or()
                        .like(SysUser::getRealName, keyword)
                        .or()
                        .like(SysUser::getPhone, keyword))
                .orderByAsc(SysUser::getId);
        Page<SysUser> userPage = page(new Page<>(page, size), wrapper);
        
        // 填充每个用户的 roleId
        if (userPage.getRecords() != null && !userPage.getRecords().isEmpty()) {
            for (SysUser user : userPage.getRecords()) {
                Long roleId = getCurrentRoleId(user.getId());
                user.setRoleId(roleId);
            }
        }
        
        return userPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser addUser(SysUser user, Long roleId) {
        // 校验 userType 和 roleId 的一致性
        validateUserRoleConsistency(user.getUserType(), roleId);
        
        // 检查当前用户是否有权限创建该类型的用户
        Set<Integer> manageableTypes = getManageableUserTypes();
        if (!manageableTypes.isEmpty() && !manageableTypes.contains(user.getUserType())) {
            String userTypeDesc = getUserTypeDescription(user.getUserType());
            throw new BusinessException("您没有权限创建" + userTypeDesc + "用户");
        }

        // 检查用户名是否已存在
        long count = count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, user.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        // 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(1);
        save(user);

        // 分配角色
        if (roleId != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(roleId);
            sysUserRoleMapper.insert(userRole);
        }
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser updateUser(SysUser user, Long roleId) {
        SysUser existUser = getById(user.getId());
        if (existUser == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 检查当前用户是否有权限操作该用户类型
        Set<Integer> manageableTypes = getManageableUserTypes();
        if (!manageableTypes.isEmpty() && !manageableTypes.contains(existUser.getUserType())) {
            String userTypeDesc = getUserTypeDescription(existUser.getUserType());
            throw new BusinessException("您没有权限编辑" + userTypeDesc + "用户");
        }

        // 如果修改了 userType 或 roleId，需要校验一致性
        Integer newUserType = user.getUserType() != null ? user.getUserType() : existUser.getUserType();
        Long newRoleId = roleId != null ? roleId : getCurrentRoleId(existUser.getId());
        if (user.getUserType() != null || roleId != null) {
            validateUserRoleConsistency(newUserType, newRoleId);
        }

        // 不更新密码（密码单独修改）
        user.setPassword(null);
        updateById(user);

        // 更新角色
        if (roleId != null) {
            sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getUserId, user.getId()));
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(roleId);
            sysUserRoleMapper.insert(userRole);
        }
        return getById(user.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 检查当前用户是否有权限操作该用户类型
        Set<Integer> manageableTypes = getManageableUserTypes();
        if (!manageableTypes.isEmpty() && !manageableTypes.contains(user.getUserType())) {
            String userTypeDesc = getUserTypeDescription(user.getUserType());
            throw new BusinessException("您没有权限删除" + userTypeDesc + "用户");
        }
        
        // 逻辑删除
        removeById(id);
        // 删除角色关联
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, id));
    }

    @Override
    public void resetPassword(Long id) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 检查当前用户是否有权限操作该用户类型
        Set<Integer> manageableTypes = getManageableUserTypes();
        if (!manageableTypes.isEmpty() && !manageableTypes.contains(user.getUserType())) {
            String userTypeDesc = getUserTypeDescription(user.getUserType());
            throw new BusinessException("您没有权限重置" + userTypeDesc + "用户的密码");
        }
        
        user.setPassword(passwordEncoder.encode("123456"));
        updateById(user);
    }

    @Override
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        // 总用户数
        stats.put("totalUsers", count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeleted, 0)));
        // 教师数
        stats.put("teacherCount", count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0).eq(SysUser::getUserType, 2)));
        // 学生数
        stats.put("studentCount", count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0).eq(SysUser::getUserType, 3)));
        // 今日新增
        stats.put("todayNewUsers", count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0)
                .ge(SysUser::getCreateTime, LocalDateTime.now().toLocalDate().atStartOfDay())));
        return stats;
    }

    /**
     * 校验 userType 和 roleId 的一致性
     * userType: 1=管理员, 2=教师, 3=学生
     * roleId: 1=ROLE_ADMIN, 2=ROLE_TEACHER, 3=ROLE_STUDENT, 4+=自定义角色
     * 
     * 规则：
     * - 管理员(userType=1)必须对应 ROLE_ADMIN (roleId=1)
     * - 教师(userType=2)可以对应 ROLE_TEACHER (roleId=2) 或其他教师类角色 (roleId>=4且role_code包含TEACHER)
     * - 学生(userType=3)必须对应 ROLE_STUDENT (roleId=3)
     */
    private void validateUserRoleConsistency(Integer userType, Long roleId) {
        if (userType == null || roleId == null) {
            return;
        }
        // 管理员必须对应 ROLE_ADMIN (id=1)
        if (userType == 1 && roleId != 1) {
            throw new BusinessException("管理员用户必须分配管理员角色");
        }
        // 教师可以对应普通教师角色(id=2)或自定义教师角色(id>=4)
        // 这里简化处理：只要不是学生角色(id=3)和管理员角色(id=1)，都允许
        if (userType == 2 && (roleId == 1 || roleId == 3)) {
            throw new BusinessException("教师用户不能分配管理员或学生角色");
        }
        // 学生可以对应 ROLE_STUDENT (id=3) 或自定义角色 (id>=4)，但不能是管理员(id=1)和教师(id=2)
        if (userType == 3 && (roleId == 1 || roleId == 2)) {
            throw new BusinessException("学生用户不能分配管理员或教师角色");
        }
    }

    /**
     * 获取用户当前的角色ID
     */
    private Long getCurrentRoleId(Long userId) {
        SysUserRole userRole = sysUserRoleMapper.selectOne(
                new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId));
        return userRole != null ? userRole.getRoleId() : null;
    }

    /**
     * 获取当前登录用户的权限列表
     */
    private Set<String> getCurrentUserPermissions() {
        org.springframework.security.core.Authentication authentication = 
            org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName();
        
        // 查询当前用户信息
        SysUser currentUser = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, currentUsername)
                .eq(SysUser::getDeleted, 0));
        
        if (currentUser == null) {
            return new HashSet<>();
        }
        
        // 获取当前用户的角色ID
        Long roleId = getCurrentRoleId(currentUser.getId());
        if (roleId == null) {
            return new HashSet<>();
        }
        
        // 查询该角色的所有权限
        List<Long> permIds = roleService.getPermissionIds(roleId);
        
        if (permIds == null || permIds.isEmpty()) {
            return new HashSet<>();
        }
        
        // 查询权限详情
        List<SysPermission> permissions = permissionMapper.selectBatchIds(permIds);
        Set<String> permCodes = new HashSet<>();
        for (SysPermission perm : permissions) {
            if (perm != null && perm.getPermCode() != null) {
                permCodes.add(perm.getPermCode());
            }
        }
        
        return permCodes;
    }

    /**
     * 根据当前用户的权限，判断可以管理哪些用户类型
     * @return Set<Integer> 可管理的用户类型集合（1=管理员, 2=教师, 3=学生）
     */
    private Set<Integer> getManageableUserTypes() {
        Set<String> permissions = getCurrentUserPermissions();
        Set<Integer> manageableTypes = new HashSet<>();
        
        // 定义用户类型管理权限
        boolean canManageStudents = permissions.contains("user:manage-students");
        boolean canManageTeachers = permissions.contains("user:manage-teachers");
        
        // 如果拥有对应的管理权限，则添加到可管理列表中
        if (canManageStudents) {
            manageableTypes.add(3); // 学生
        }
        if (canManageTeachers) {
            manageableTypes.add(2); // 教师
        }
        
        // 如果没有明确的用户类型管理权限，但有基础的用户管理权限，则默认可以管理所有用户（向后兼容）
        if (!canManageStudents && !canManageTeachers) {
            if (permissions.contains("user:list") || permissions.contains("user:add") || 
                permissions.contains("user:edit") || permissions.contains("user:delete")) {
                manageableTypes.add(1); // 管理员
                manageableTypes.add(2); // 教师
                manageableTypes.add(3); // 学生
            }
        }
        
        return manageableTypes;
    }

    /**
     * 获取用户类型的中文描述
     */
    private String getUserTypeDescription(Integer userType) {
        switch (userType) {
            case 1:
                return "管理员";
            case 2:
                return "教师";
            case 3:
                return "学生";
            default:
                return "未知类型";
        }
    }
}
