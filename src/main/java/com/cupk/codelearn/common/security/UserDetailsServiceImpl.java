package com.cupk.codelearn.common.security;

import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import com.cupk.codelearn.module.role.mapper.SysRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 自定义 UserDetailsService
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .eq(SysUser::getDeleted, 0)
        );

        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }

        if (user.getStatus() == 0) {
            throw new UsernameNotFoundException("用户已被禁用：" + username);
        }

        // 查询用户角色和权限
        List<String> roleCodes = sysRoleMapper.selectRoleCodesByUserId(user.getId());
        List<String> permCodes = sysRoleMapper.selectPermissionCodesByUserId(user.getId());

        List<SimpleGrantedAuthority> authorities = new java.util.ArrayList<>();
        // 角色以 ROLE_ 前缀存入（Spring Security hasRole 要求）
        roleCodes.forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        // 权限直接存入（Spring Security hasAuthority 使用）
        permCodes.forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                authorities
        );
    }
}
