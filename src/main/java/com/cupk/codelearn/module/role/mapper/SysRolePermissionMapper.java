package com.cupk.codelearn.module.role.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.codelearn.module.role.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色权限关联 Mapper
 */
@Mapper
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {
}
