-- ========================================
-- 添加用户类型管理权限
-- 用于区分"只能管理学生"和"只能管理教师"的角色
-- ========================================

-- 添加新权限：管理学生用户
INSERT INTO `t_sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `icon`, `sort_order`) VALUES
(32, 2, '管理学生', 'user:manage-students', 2, NULL, NULL, 4);

-- 添加新权限：管理教师用户
INSERT INTO `t_sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `icon`, `sort_order`) VALUES
(33, 2, '管理教师', 'user:manage-teachers', 2, NULL, NULL, 5);

-- 给管理员角色（roleId=1）分配这两个新权限
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (1, 32);
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (1, 33);

-- 给教师角色（roleId=2）分配"管理学生"权限
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (2, 32);

-- 说明：
-- 1. user:manage-students - 拥有此权限的角色可以管理学生用户（userType=3）
-- 2. user:manage-teachers - 拥有此权限的角色可以管理教师用户（userType=2）
-- 3. 如果同时拥有两个权限，则可以管理所有用户
-- 4. 如果没有这两个权限，但有 user:list 等基础权限，则默认可以管理所有用户（向后兼容）
