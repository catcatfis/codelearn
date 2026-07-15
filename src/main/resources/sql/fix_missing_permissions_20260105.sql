-- ============================================================
-- 修复缺失权限脚本
-- 执行日期: 2026-01-05
-- 说明: 添加代码中使用但数据库中不存在的权限
-- ============================================================

-- 1. 添加 exam:submit 权限（学生提交考试）
INSERT INTO t_sys_permission (perm_code, perm_name, parent_id, perm_type, sort_order) 
VALUES ('exam:submit', '提交考试', 17, 2, 20)
ON DUPLICATE KEY UPDATE perm_name = perm_name;

-- 2. 添加 exam:view-scores 权限（查看考试成绩）
INSERT INTO t_sys_permission (perm_code, perm_name, parent_id, perm_type, sort_order) 
VALUES ('exam:view-scores', '查看考试成绩', 17, 2, 22)
ON DUPLICATE KEY UPDATE perm_name = perm_name;

-- 验证是否添加成功
SELECT id, perm_code, perm_name FROM t_sys_permission WHERE perm_code IN ('exam:submit', 'exam:view-scores');

-- ============================================================
-- 将新权限分配给相关角色
-- ============================================================

-- 学生角色(id=3)需要 exam:submit 权限来提交考试
INSERT INTO t_sys_role_permission (role_id, perm_id) 
SELECT 3, p.id FROM t_sys_permission p WHERE p.perm_code = 'exam:submit'
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 课代表角色(id=4)需要 exam:submit 和 exam:view-scores 权限
INSERT INTO t_sys_role_permission (role_id, perm_id) 
SELECT 4, p.id FROM t_sys_permission p WHERE p.perm_code IN ('exam:submit', 'exam:view-scores')
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 验证权限分配
SELECT r.role_name, p.perm_code, p.perm_name 
FROM t_sys_role_permission rp 
JOIN t_sys_role r ON rp.role_id = r.id 
JOIN t_sys_permission p ON rp.perm_id = p.id 
WHERE p.perm_code IN ('exam:submit', 'exam:view-scores')
ORDER BY r.sort_order, p.sort_order;
