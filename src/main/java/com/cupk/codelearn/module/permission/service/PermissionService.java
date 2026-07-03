package com.cupk.codelearn.module.permission.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.codelearn.module.permission.entity.SysPermission;

import java.util.List;

/**
 * 权限服务接口
 */
public interface PermissionService extends IService<SysPermission> {

    /**
     * 获取权限树
     */
    List<SysPermission> tree();
}
