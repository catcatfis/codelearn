-- ============================================================
-- 一次性修复脚本：恢复 init.sql 中缺失的所有更新
-- 执行时机：数据库已执行 init.sql 后
-- ============================================================

-- -----------------------------------------------------------
-- 1. 添加用户类型细分权限（add_user_management_permissions_20260105.sql）
-- -----------------------------------------------------------
INSERT INTO `t_sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `icon`, `sort_order`) VALUES
(32, 2, '管理学生', 'user:manage-students', 2, NULL, NULL, 4),
(33, 2, '管理教师', 'user:manage-teachers', 2, NULL, NULL, 5)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name);

-- 给管理员角色分配这两个新权限
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (1, 32), (1, 33)
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 给教师角色分配"管理学生"权限
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (2, 32)
ON DUPLICATE KEY UPDATE role_id = role_id;

-- -----------------------------------------------------------
-- 2. 添加考试补充权限（fix_missing_permissions_20260105.sql）
-- -----------------------------------------------------------
INSERT INTO `t_sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `icon`, `sort_order`) VALUES
(34, 17, '提交考试', 'exam:submit', 2, NULL, NULL, 20),
(35, 17, '查看考试成绩', 'exam:view-scores', 2, NULL, NULL, 22)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name);

-- 给学生角色分配 exam:submit 和 exam:view-scores
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (3, 34), (3, 35)
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 给管理员角色也分配
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (1, 34), (1, 35)
ON DUPLICATE KEY UPDATE role_id = role_id;

-- -----------------------------------------------------------
-- 3. 修复教师角色缺少 role:list 权限（fix_teacher_role_permission_20260105.sql）
-- -----------------------------------------------------------
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES (2, 6)
ON DUPLICATE KEY UPDATE role_id = role_id;

-- -----------------------------------------------------------
-- 4. 修复用户 userType 和 roleId 不一致（fix_user_role_consistency_20260105.sql）
-- -----------------------------------------------------------
UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 1
WHERE u.deleted = 0 AND u.user_type = 1 AND ur.role_id != 1;

UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 2
WHERE u.deleted = 0 AND u.user_type = 2 AND ur.role_id != 2;

UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 3
WHERE u.deleted = 0 AND u.user_type = 3 AND ur.role_id != 3;
