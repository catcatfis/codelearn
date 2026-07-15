-- ============================================================
-- 创建自定义角色示例脚本
-- 执行日期: 2026-01-05
-- ============================================================

-- 说明：
-- 1. 教师类角色（userType=2）可以拥有 roleId >= 2 的任意角色
-- 2. 学生类角色（userType=3）只能拥有 roleId = 3 或 >= 4 的自定义角色
-- 3. 管理员角色（userType=1）必须对应 roleId = 1

-- ============================================================
-- 示例1：创建"课代表"角色（已完成）
-- ============================================================
-- INSERT INTO t_sys_role (role_name, role_code, description, sort_order, status) 
-- VALUES ('课代表', 'ROLE_CLASS_REPRESENTATIVE', '课代表角色，拥有查看班级成绩等额外权限', 5, 1);
-- 
-- -- 课代表权限：学生基础权限 + 数据看板完整权限
-- INSERT INTO t_sys_role_permission (role_id, perm_id) VALUES
-- (4,11),  -- course:list 课程列表
-- (4,18),  -- exam:list 考试列表
-- (4,21),  -- enrollment:manage 选课管理
-- (4,22),  -- mycourse:manage 我的课程
-- (4,23),  -- data:manage 数据分析
-- (4,24),  -- data:dashboard 数据看板
-- (4,25);  -- ai:assistant AI助手

-- ============================================================
-- 示例2：创建"教研组长"角色
-- ============================================================
-- INSERT INTO t_sys_role (role_name, role_code, description, sort_order, status) 
-- VALUES ('教研组长', 'ROLE_TEACHING_LEADER', '教研组长，拥有教师所有权限+用户管理权限', 6, 1);
-- 
-- -- 教研组长权限：教师所有权限 + 用户列表查看 + 系统日志
-- INSERT INTO t_sys_role_permission (role_id, perm_id) VALUES
-- -- 课程管理
-- (5,10),(5,11),(5,12),(5,13),(5,14),(5,15),(5,16),
-- -- 考试管理
-- (5,17),(5,18),(5,19),(5,20),(5,28),(5,29),
-- -- 数据分析
-- (5,23),(5,24),
-- -- AI助手
-- (5,25),
-- -- 角色查看
-- (5,6),
-- -- 额外权限：用户列表查看
-- (5,2),
-- -- 额外权限：系统日志查看
-- (5,27);

-- ============================================================
-- 示例3：创建"学科带头人"角色
-- ============================================================
-- INSERT INTO t_sys_role (role_name, role_code, description, sort_order, status) 
-- VALUES ('学科带头人', 'ROLE_SUBJECT_LEADER', '学科带头人，拥有课程审批权限', 7, 1);
-- 
-- -- 学科带头人权限：教师所有权限 + 课程审核相关权限（需要先在permission表中添加相应权限）
-- INSERT INTO t_sys_role_permission (role_id, perm_id) VALUES
-- -- 课程管理
-- (6,10),(6,11),(6,12),(6,13),(6,14),(6,15),(6,16),
-- -- 考试管理
-- (6,17),(6,18),(6,19),(6,20),(6,28),(6,29),
-- -- 数据分析
-- (6,23),(6,24),
-- -- AI助手
-- (6,25),
-- -- 角色查看
-- (6,6);

-- ============================================================
-- 查询当前所有角色及其权限
-- ============================================================
SELECT 
    r.id AS role_id,
    r.role_name,
    r.role_code,
    GROUP_CONCAT(p.perm_code ORDER BY p.perm_code SEPARATOR ', ') AS permissions
FROM t_sys_role r
LEFT JOIN t_sys_role_permission rp ON r.id = rp.role_id
LEFT JOIN t_sys_permission p ON rp.perm_id = p.id
WHERE r.status = 1
GROUP BY r.id, r.role_name, r.role_code
ORDER BY r.sort_order;
