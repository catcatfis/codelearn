package com.cupk.codelearn.module.role.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.exception.BusinessException;
import com.cupk.codelearn.module.permission.entity.SysPermission;
import com.cupk.codelearn.module.permission.mapper.SysPermissionMapper;
import com.cupk.codelearn.module.role.entity.SysRole;
import com.cupk.codelearn.module.role.entity.SysRolePermission;
import com.cupk.codelearn.module.role.entity.SysUserRole;
import com.cupk.codelearn.module.role.mapper.SysRoleMapper;
import com.cupk.codelearn.module.role.mapper.SysRolePermissionMapper;
import com.cupk.codelearn.module.role.mapper.SysUserRoleMapper;
import com.cupk.codelearn.module.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements RoleService {

    private final SysRoleMapper sysRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysRole add(SysRole role) {
        log.info("新增角色: {}", role.getRoleName());
        // 校验角色编码唯一性
        if (StringUtils.hasText(role.getRoleCode())) {
            long count = sysRoleMapper.selectCount(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, role.getRoleCode()));
            if (count > 0) {
                throw new BusinessException("角色编码已存在：" + role.getRoleCode());
            }
        }
        sysRoleMapper.insert(role);
        return role;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysRole update(Long id, SysRole role) {
        log.info("更新角色, id={}", id);
        SysRole existing = sysRoleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("角色不存在");
        }
        // 校验角色编码唯一性（排除自身）
        if (StringUtils.hasText(role.getRoleCode()) && !role.getRoleCode().equals(existing.getRoleCode())) {
            long count = sysRoleMapper.selectCount(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, role.getRoleCode()));
            if (count > 0) {
                throw new BusinessException("角色编码已存在：" + role.getRoleCode());
            }
        }
        role.setId(id);
        sysRoleMapper.updateById(role);
        return role;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        log.info("删除角色, id={}", id);
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        if ("ROLE_ADMIN".equals(role.getRoleCode())) {
            throw new BusinessException("不允许删除管理员角色");
        }
        // 检查是否有用户正在使用该角色
        long userCount = sysUserRoleMapper.selectCount(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (userCount > 0) {
            throw new BusinessException("该角色下还有 " + userCount + " 个用户，无法删除");
        }
        sysRoleMapper.deleteById(id);
        sysRolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        log.info("为角色分配权限, roleId={}, permCount={}", roleId, permissionIds.size());
        
        // 过滤掉纯分组权限（仅用于组织权限树结构，无实际功能）
        // 这些权限的 perm_code 以 :manage 结尾且 parent_id = 0
        Set<String> groupOnlyPermCodes = new HashSet<>(Arrays.asList(
            "system:manage", "course:manage", "chapter:manage", "exam:manage", "data:manage"
        ));
        
        // 查询所有权限信息，过滤掉纯分组权限
        List<SysPermission> allPerms = sysPermissionMapper.selectList(null);
        Map<Long, SysPermission> permMap = allPerms.stream()
                .collect(Collectors.toMap(SysPermission::getId, p -> p));
        
        List<Long> filteredPermIds = permissionIds.stream()
                .filter(permId -> {
                    SysPermission perm = permMap.get(permId);
                    if (perm == null) return false;
                    // 排除纯分组权限
                    return !groupOnlyPermCodes.contains(perm.getPermCode());
                })
                .collect(Collectors.toList());
        
        log.info("过滤后实际保存的权限数量: {}", filteredPermIds.size());
        
        // 删除旧权限
        sysRolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        // 添加新权限
        for (Long permId : filteredPermIds) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleId(roleId);
            rp.setPermId(permId);
            sysRolePermissionMapper.insert(rp);
        }
    }

    @Override
    public List<Long> getPermissionIds(Long roleId) {
        return sysRolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>()
                        .eq(SysRolePermission::getRoleId, roleId))
                .stream().map(SysRolePermission::getPermId).toList();
    }
}
