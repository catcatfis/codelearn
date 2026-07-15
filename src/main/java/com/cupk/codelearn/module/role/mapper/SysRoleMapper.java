package com.cupk.codelearn.module.role.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.codelearn.module.role.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 根据用户ID查询角色编码列表
     */
    @Select("SELECT r.role_code FROM t_sys_role r " +
            "INNER JOIN t_sys_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND r.status = 1")
    List<String> selectRoleCodesByUserId(Long userId);

    /**
     * 根据用户ID查询权限编码列表
     */
    @Select("SELECT p.perm_code FROM t_sys_permission p " +
            "INNER JOIN t_sys_role_permission rp ON p.id = rp.perm_id " +
            "INNER JOIN t_sys_user_role ur ON rp.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<String> selectPermissionCodesByUserId(Long userId);
}
