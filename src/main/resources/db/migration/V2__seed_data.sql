-- 内置角色（管理员账号由 AdminAccountInitializer 按 app.admin 配置在启动时创建）
INSERT INTO sys_role (id, role_code, role_name, status, remark, create_by, update_by)
VALUES (1, 'ADMIN', '系统管理员', 1, '内置角色', 0, 0),
       (2, 'USER', '普通用户', 1, '内置角色', 0, 0);
