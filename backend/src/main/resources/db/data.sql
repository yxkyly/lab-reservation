-- =====================================================================
-- 高校实验室设备预约与审批系统  种子数据脚本 (data.sql)
-- 全部语句使用 INSERT IGNORE，可重复执行；演示账号密码均为明文经 BCrypt 加密后的哈希
-- 演示账号：admin/admin123  teacher/teacher123  keeper/keeper123  student/student123  student2/student123
-- =====================================================================

-- 角色
USE lab_reservation;

INSERT IGNORE INTO sys_role (id, code, name, description) VALUES (1, 'SUPER_ADMIN', '超级管理员', '拥有系统全部权限');
INSERT IGNORE INTO sys_role (id, code, name, description) VALUES (2, 'LAB_TEACHER', '实验室老师', '负责审核学生的设备预约申请');
INSERT IGNORE INTO sys_role (id, code, name, description) VALUES (3, 'EQUIPMENT_ADMIN', '设备管理员', '负责维护设备信息，办理设备领用与归还');
INSERT IGNORE INTO sys_role (id, code, name, description) VALUES (4, 'STUDENT', '学生', '可以查询设备并提交预约申请');

-- 权限（接口/操作级）
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (1, 'user:list', '用户列表');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (2, 'user:view', '用户详情');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (3, 'user:create', '新增用户');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (4, 'user:update', '修改用户');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (5, 'user:delete', '删除用户');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (6, 'user:status', '启用/禁用用户');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (7, 'user:assign-role', '给用户分配角色');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (8, 'role:list', '角色列表');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (9, 'role:view', '角色详情');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (10, 'role:create', '新增角色');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (11, 'role:update', '修改角色');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (12, 'role:delete', '删除角色');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (13, 'role:assign-permission', '给角色分配权限');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (14, 'lab:list', '实验室列表');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (15, 'lab:view', '实验室详情');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (16, 'lab:create', '新增实验室');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (17, 'lab:update', '修改实验室');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (18, 'lab:delete', '删除实验室');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (19, 'equipment:list', '设备列表');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (20, 'equipment:view', '设备详情');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (21, 'equipment:create', '新增设备');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (22, 'equipment:update', '修改设备');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (23, 'equipment:delete', '删除设备');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (24, 'reservation:list', '预约单列表');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (25, 'reservation:view', '预约单详情');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (26, 'reservation:create', '提交预约');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (27, 'reservation:update', '修改本人待审核预约');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (28, 'reservation:delete', '删除本人待审核预约');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (29, 'reservation:cancel', '取消本人预约');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (30, 'reservation:audit', '审核预约');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (31, 'reservation:use', '办理设备领用');
INSERT IGNORE INTO sys_permission (id, code, name) VALUES (32, 'reservation:complete', '办理设备归还');

-- 用户（密码为 BCrypt 哈希）
INSERT IGNORE INTO sys_user (id, username, password, nickname, email) VALUES (1, 'admin', '$2a$10$P2lWbH0lwhhCgVkQYpalF.i24I55bE6WSrDiCjKk7zxmACMaKnrMa', '系统管理员', 'admin@lab.edu.cn');
INSERT IGNORE INTO sys_user (id, username, password, nickname, email) VALUES (2, 'teacher', '$2a$10$U7kiAcM/X39Yfp92T0auQezZ2VLsx25wLGAq7tRGe6q8hvVH8FTbu', '王老师', 'teacher@lab.edu.cn');
INSERT IGNORE INTO sys_user (id, username, password, nickname, email) VALUES (3, 'keeper', '$2a$10$BZeSGdE/CueKJgXjvO2mSuVAoahk9y/tTeEee0c.0fxCzM6MDXZAG', '李工', 'keeper@lab.edu.cn');
INSERT IGNORE INTO sys_user (id, username, password, nickname, email) VALUES (4, 'student', '$2a$10$kh7mrNYoTyjR.HQkrgTEDeJ3yIGuyy0yArkDzwCiRaf4phc0uIsI6', '张三', 'student@lab.edu.cn');
INSERT IGNORE INTO sys_user (id, username, password, nickname, email) VALUES (5, 'student2', '$2a$10$kh7mrNYoTyjR.HQkrgTEDeJ3yIGuyy0yArkDzwCiRaf4phc0uIsI6', '李四', 'student2@lab.edu.cn');

-- 用户-角色
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 1);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (2, 2);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (3, 3);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (4, 4);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (5, 4);

-- 角色-权限
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 1);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 2);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 3);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 4);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 5);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 6);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 7);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 8);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 9);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 10);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 11);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 12);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 13);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 14);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 15);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 16);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 17);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 18);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 19);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 20);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 21);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 22);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 23);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 24);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 25);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 26);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 27);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 28);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 29);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 30);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 31);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (1, 32);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 14);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 15);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 19);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 20);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 24);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 25);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (2, 30);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 14);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 15);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 19);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 20);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 21);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 22);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 23);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 24);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 25);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 31);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (3, 32);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 14);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 15);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 19);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 20);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 24);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 25);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 26);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 27);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 28);
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (4, 29);

-- 实验室
INSERT IGNORE INTO lab (id, name, location, capacity, description) VALUES (1, '人工智能实验室', '实训楼A301', 40, '开展机器学习、深度学习与计算机视觉相关实验');
INSERT IGNORE INTO lab (id, name, location, capacity, description) VALUES (2, '计算机网络实验室', '实训楼A402', 36, '开展路由交换、网络协议分析与网络安全相关实验');
INSERT IGNORE INTO lab (id, name, location, capacity, description) VALUES (3, '嵌入式系统实验室', '实训楼B205', 30, '开展单片机、嵌入式开发与硬件调试相关实验');

-- 设备
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (1, 1, 'EQ-AI-001', 'GPU 计算服务器', 'DGX-A100', 'AVAILABLE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (2, 1, 'EQ-AI-002', '机器视觉实验平台', 'MV-200', 'AVAILABLE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (3, 1, 'EQ-AI-003', '深度学习工作站', 'WS-800', 'IN_USE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (4, 2, 'EQ-NET-001', '网络交换机实训机柜', 'SW-48', 'AVAILABLE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (5, 2, 'EQ-NET-002', '无线网络测试仪', 'WL-100', 'AVAILABLE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (6, 3, 'EQ-EMB-001', '嵌入式开发实验箱', 'EMB-32', 'AVAILABLE');
INSERT IGNORE INTO equipment (id, lab_id, code, name, model, status) VALUES (7, 3, 'EQ-EMB-002', '逻辑分析仪', 'LA-16', 'MAINTENANCE');

-- 预约单（覆盖 待审核/已通过/使用中/已完成 四种状态）
INSERT IGNORE INTO reservation (id, user_id, equipment_id, lab_id, start_time, end_time, purpose, status, reviewer_id, review_comment, review_time) VALUES
(1, 4, 1, 1, '2027-01-05 09:00:00', '2027-01-05 12:00:00', '图像识别课程实验', 'PENDING', NULL, NULL, NULL),
(2, 4, 2, 1, '2027-01-06 14:00:00', '2027-01-06 17:00:00', '机器视觉课程实验', 'APPROVED', 2, '同意，请按时使用', '2026-12-28 10:00:00'),
(3, 4, 3, 1, '2026-12-29 09:00:00', '2026-12-29 17:00:00', '深度学习模型训练', 'IN_USE', 2, '同意', '2026-12-27 15:30:00'),
(4, 4, 4, 2, '2026-12-25 14:00:00', '2026-12-25 16:00:00', '计算机网络实验', 'COMPLETED', 2, '同意', '2026-12-24 09:00:00'),
(5, 5, 1, 1, '2027-01-07 09:00:00', '2027-01-07 11:00:00', '毕业设计数据采集', 'PENDING', NULL, NULL, NULL);
