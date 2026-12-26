-- 多租户与统一文件表（共享库 + tenant_id 隔离）

-- 租户表
CREATE TABLE sys_tenant (
    id          BIGINT       NOT NULL COMMENT '主键',
    tenant_code VARCHAR(32)  NOT NULL COMMENT '租户编码',
    tenant_name VARCHAR(64)  NOT NULL COMMENT '租户名称',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0 禁用，1 启用',
    remark      VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_by   BIGINT       NOT NULL DEFAULT 0 COMMENT '创建人',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT       NOT NULL DEFAULT 0 COMMENT '更新人',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_tenant_code (tenant_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '租户';

-- 内置默认租户（ID 固定为 1，登录未传 tenantCode 时使用）
INSERT INTO sys_tenant (id, tenant_code, tenant_name, status, remark, create_by, update_by)
VALUES (1, 'default', '默认租户', 1, '系统内置租户', 0, 0);

-- 现有系统表增加 tenant_id，历史数据归属默认租户
ALTER TABLE sys_user
    ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户 ID' AFTER id,
    ADD KEY idx_sys_user_tenant_username (tenant_id, username);

ALTER TABLE sys_role
    ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户 ID' AFTER id,
    ADD KEY idx_sys_role_tenant_code (tenant_id, role_code);

ALTER TABLE sys_user_role
    ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户 ID' AFTER role_id,
    ADD KEY idx_sys_user_role_tenant (tenant_id);

-- 统一文件表：记录原始文件信息、存储路径与 MD5
CREATE TABLE sys_file (
    id            BIGINT       NOT NULL COMMENT '主键',
    tenant_id     BIGINT       NOT NULL DEFAULT 1 COMMENT '租户 ID',
    original_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
    stored_name   VARCHAR(255) NOT NULL COMMENT '存储文件名',
    storage_path  VARCHAR(512) NOT NULL COMMENT '相对存储路径',
    storage_type  VARCHAR(32)  NOT NULL DEFAULT 'local' COMMENT '存储类型',
    ext           VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '扩展名',
    content_type  VARCHAR(128) NOT NULL DEFAULT '' COMMENT 'MIME 类型',
    file_size     BIGINT       NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
    md5           CHAR(32)     NOT NULL COMMENT '文件 MD5',
    create_by     BIGINT       NOT NULL DEFAULT 0 COMMENT '创建人',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by     BIGINT       NOT NULL DEFAULT 0 COMMENT '更新人',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常，1 已删除',
    PRIMARY KEY (id),
    KEY idx_sys_file_tenant_md5 (tenant_id, md5),
    KEY idx_sys_file_tenant_create_time (tenant_id, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统文件';
