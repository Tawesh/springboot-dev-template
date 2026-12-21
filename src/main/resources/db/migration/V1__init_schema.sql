-- 系统用户
CREATE TABLE sys_user (
    id              BIGINT       NOT NULL COMMENT '主键',
    username        VARCHAR(64)  NOT NULL COMMENT '登录名',
    password        VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    nickname        VARCHAR(64)  NOT NULL COMMENT '昵称',
    email           VARCHAR(128) NOT NULL DEFAULT '' COMMENT '邮箱',
    phone           VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '手机号',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0 禁用，1 启用',
    last_login_time DATETIME     NULL COMMENT '最后登录时间',
    last_login_ip   VARCHAR(64)  NULL COMMENT '最后登录 IP',
    remark          VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_by       BIGINT       NOT NULL DEFAULT 0 COMMENT '创建人',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by       BIGINT       NOT NULL DEFAULT 0 COMMENT '更新人',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (id),
    KEY idx_sys_user_username (username),
    KEY idx_sys_user_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统用户';

-- 系统角色
CREATE TABLE sys_role (
    id          BIGINT       NOT NULL COMMENT '主键',
    role_code   VARCHAR(64)  NOT NULL COMMENT '角色编码',
    role_name   VARCHAR(64)  NOT NULL COMMENT '角色名称',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0 禁用，1 启用',
    remark      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_by   BIGINT       NOT NULL DEFAULT 0 COMMENT '创建人',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       NOT NULL DEFAULT 0 COMMENT '更新人',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (id),
    KEY idx_sys_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统角色';

-- 用户角色关联
CREATE TABLE sys_user_role (
    user_id BIGINT NOT NULL COMMENT '用户 ID',
    role_id BIGINT NOT NULL COMMENT '角色 ID',
    PRIMARY KEY (user_id, role_id),
    KEY idx_sys_user_role_role (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户角色关联';
