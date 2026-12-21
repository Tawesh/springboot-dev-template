-- 内置角色
INSERT INTO sys_role (id, role_code, role_name, status, remark, create_by, update_by)
VALUES (1, 'ADMIN', '系统管理员', 1, '内置角色', 0, 0),
       (2, 'USER', '普通用户', 1, '内置角色', 0, 0);

-- 内置管理员：admin / 123456（BCrypt），首次登录后请立即修改密码
INSERT INTO sys_user (id, username, password, nickname, email, phone, status, remark, create_by, update_by)
VALUES (1, 'admin', '$2a$10$A4M8CeXgew3Ytp2JiGTN1OrkDkFLHkth5PfI46phrAyQlk1mPl8Aq', '系统管理员', '', '', 1,
        '内置管理员，首次登录后请修改密码', 0, 0);

INSERT INTO sys_user_role (user_id, role_id)
VALUES (1, 1);
