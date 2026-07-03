package com.cupk.codelearn.module.role.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.codelearn.module.role.entity.SysRole;

import java.util.List;

/**
 * 角色服务接口
 */
public interface RoleService extends IService<SysRole> {

    /**
     * 添加角色及默认权限
     */
    SysRole add(SysRole role);

    /**
     * 更新角色
     */
    SysRole update(Long id, SysRole role);

    /**
     * 删除角色及关联数据
     */
    void delete(Long id);

    /**
     * 分配权限
     */
    void assignPermissions(Long roleId, List<Long> permissionIds);

    /**
     * 查询角色权限ID列表
     */
    List<Long> getPermissionIds(Long roleId);
}
