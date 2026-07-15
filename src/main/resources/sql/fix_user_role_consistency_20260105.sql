-- ============================================================
-- 修复用户 userType 和 roleId 不一致的问题
-- 执行日期: 2026-01-05
-- ============================================================

-- 1. 检查是否存在不一致的数据（应该返回空结果）
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    ur.role_id,
    r.role_code,
    CASE 
        WHEN u.user_type = 1 AND ur.role_id != 1 THEN '管理员用户但角色不是ROLE_ADMIN'
        WHEN u.user_type = 2 AND ur.role_id != 2 THEN '教师用户但角色不是ROLE_TEACHER'
        WHEN u.user_type = 3 AND ur.role_id != 3 THEN '学生用户但角色不是ROLE_STUDENT'
        ELSE '正常'
    END AS issue_description
FROM t_sys_user u
INNER JOIN t_sys_user_role ur ON u.id = ur.user_id
INNER JOIN t_sys_role r ON ur.role_id = r.id
WHERE u.deleted = 0
AND (
    (u.user_type = 1 AND ur.role_id != 1) OR
    (u.user_type = 2 AND ur.role_id != 2) OR
    (u.user_type = 3 AND ur.role_id != 3)
);

-- 2. 修复不一致的数据（根据 userType 修正 roleId）
-- 管理员用户(userType=1)但角色不是1的，修正为角色1
UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 1
WHERE u.deleted = 0 AND u.user_type = 1 AND ur.role_id != 1;

-- 教师用户(userType=2)但角色不是2的，修正为角色2
UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 2
WHERE u.deleted = 0 AND u.user_type = 2 AND ur.role_id != 2;

-- 学生用户(userType=3)但角色不是3的，修正为角色3
UPDATE t_sys_user_role ur
INNER JOIN t_sys_user u ON ur.user_id = u.id
SET ur.role_id = 3
WHERE u.deleted = 0 AND u.user_type = 3 AND ur.role_id != 3;

-- 3. 验证修复结果（应该返回空结果）
SELECT 
    u.id AS user_id,
    u.username,
    u.user_type,
    ur.role_id,
    r.role_code
FROM t_sys_user u
INNER JOIN t_sys_user_role ur ON u.id = ur.user_id
INNER JOIN t_sys_role r ON ur.role_id = r.id
WHERE u.deleted = 0
AND (
    (u.user_type = 1 AND ur.role_id != 1) OR
    (u.user_type = 2 AND ur.role_id != 2) OR
    (u.user_type = 3 AND ur.role_id != 3)
);
