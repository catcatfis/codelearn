-- ============================================================
-- 权限数据更新脚本
-- 用途：将权限树与实际项目功能对齐
-- 执行时机：数据库已初始化后更新
-- 注意：会清空现有权限数据并重新初始化
-- ============================================================

-- 1. 清空角色权限关联
DELETE FROM t_sys_role_permission;

-- 2. 清空权限表
DELETE FROM t_sys_permission;

-- 3. 重置自增（可选，MySQL）
-- ALTER TABLE t_sys_permission AUTO_INCREMENT = 1;

-- 4. 插入新的权限数据（与实际功能模块对齐）
INSERT INTO `t_sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `icon`, `sort_order`) VALUES
-- 系统管理
(1,  0, '系统管理',   'system:manage',      1, '/system',      'Setting',      1),
(2,  1, '用户管理',   'user:list',           1, '/user',        'User',         1),
(3,  2, '添加用户',   'user:add',            2, NULL,           NULL,           1),
(4,  2, '编辑用户',   'user:edit',           2, NULL,           NULL,           2),
(5,  2, '删除用户',   'user:delete',         2, NULL,           NULL,           3),
(6,  1, '角色管理',   'role:list',           1, '/role',        'UserFilled',   2),
(7,  6, '添加角色',   'role:add',            2, NULL,           NULL,           1),
(8,  6, '编辑角色',   'role:edit',           2, NULL,           NULL,           2),
(9,  6, '删除角色',   'role:delete',         2, NULL,           NULL,           3),
-- 课程管理
(10, 0, '课程管理',   'course:manage',       1, '/course',      'Reading',      2),
(11, 10, '课程列表',   'course:list',         1, '/course/list', 'List',         1),
(12, 10, '添加课程',   'course:add',          2, NULL,           NULL,           2),
(13, 10, '编辑课程',   'course:edit',         2, NULL,           NULL,           3),
(14, 10, '删除课程',   'course:delete',       2, NULL,           NULL,           4),
(15, 10, '章节管理',   'chapter:manage',      1, '/chapter',     'FolderOpened', 5),
(16, 10, '先修关系',   'prerequisite:manage', 1, '/prerequisite','Share',        6),
-- 考试管理
(17, 0, '考试管理',   'exam:manage',         1, '/exam',        'EditPen',      3),
(18, 17, '考试列表',   'exam:list',           1, '/exam/list',   'List',         1),
(19, 17, '创建考试',   'exam:add',            2, NULL,           NULL,           2),
(20, 17, '批改试卷',   'exam:grade',          2, NULL,           NULL,           3),
(28, 17, '编辑考试',   'exam:edit',           2, NULL,           NULL,           4),
(29, 17, '删除考试',   'exam:delete',         2, NULL,           NULL,           5),
-- 学生功能
(21, 0, '选课管理',   'enrollment:manage',   1, '/enrollment',  'Notebook',     4),
(22, 0, '我的课程',   'mycourse:manage',     1, '/mycourse',    'Collection',   5),
-- 数据分析
(23, 0, '数据分析',   'data:manage',         1, '/dashboard',   'DataAnalysis', 6),
(24, 23, '数据看板',   'data:dashboard',      1, '/dashboard',   'PieChart',     1),
-- 其他
(25, 0, 'AI助手',     'ai:assistant',        1, '/ai',          'MagicStick',   7),
(27, 0, '系统日志',   'log:list',            1, '/log',         'Document',     9);

-- 5. 角色权限关联（管理员拥有所有权限）
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),
(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),(1,16),
(1,17),(1,18),(1,19),(1,20),(1,28),(1,29),
(1,21),(1,22),(1,23),(1,24),(1,25),(1,27);

-- 教师权限（课程管理、考试管理含批改/编辑/删除、数据分析、AI助手）
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES
(2,10),(2,11),(2,12),(2,13),(2,14),(2,15),(2,16),
(2,17),(2,18),(2,19),(2,20),(2,28),(2,29),
(2,23),(2,24),(2,25);

-- 学生权限（课程浏览、考试参加、选课、我的课程、数据看板、AI助手）
INSERT INTO `t_sys_role_permission` (`role_id`, `perm_id`) VALUES
(3,11),(3,18),(3,21),(3,22),(3,24),(3,25);
