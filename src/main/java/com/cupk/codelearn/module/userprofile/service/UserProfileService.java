package com.cupk.codelearn.module.userprofile.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.codelearn.common.exception.BusinessException;
import com.cupk.codelearn.common.security.JwtUtils;
import com.cupk.codelearn.common.security.Md5PasswordEncoder;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 用户个人中心服务
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final SysUserMapper sysUserMapper;
    private final JwtUtils jwtUtils;
    private final Md5PasswordEncoder passwordEncoder;

    /**
     * 获取当前登录用户信息
     */
    public SysUser getCurrentUser() {
        Long userId = getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user != null) {
            user.setPassword(null);
        }
        return user;
    }

    /**
     * 更新当前用户个人资料
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUser updateProfile(Map<String, Object> data) {
        Long userId = getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (data.containsKey("realName")) {
            user.setRealName((String) data.get("realName"));
        }
        if (data.containsKey("phone")) {
            user.setPhone((String) data.get("phone"));
        }
        if (data.containsKey("email")) {
            user.setEmail((String) data.get("email"));
        }
        if (data.containsKey("avatar")) {
            user.setAvatar((String) data.get("avatar"));
        }
        user.setPassword(null);
        sysUserMapper.updateById(user);
        SysUser updated = sysUserMapper.selectById(userId);
        if (updated != null) {
            updated.setPassword(null);
        }
        return updated;
    }

    /**
     * 修改密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(String oldPwd, String newPwd) {
        Long userId = getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!passwordEncoder.matches(oldPwd, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPwd));
        sysUserMapper.updateById(user);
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
}
