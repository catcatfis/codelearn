-- 修复教师角色缺少 role:list 权限的问题
-- 问题：教师在用户管理页面无法加载角色列表，导致"网络错误"提示
-- 原因：教师角色（role_id=2）没有 role:list 权限（perm_id=6）
-- 解决：给教师角色添加查看角色的权限

INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (2, 6)
ON DUPLICATE KEY UPDATE perm_id = perm_id;
