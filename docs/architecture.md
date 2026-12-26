# 架构说明

## 1. 总体分层

```text
┌─────────────────────────────────────────────────────────────┐
│  Filter: TraceIdFilter（生成 traceId 写入 MDC 与响应头）      │
├─────────────────────────────────────────────────────────────┤
│  Interceptor: AuthInterceptor（JWT + Redis 会话 + 角色校验）  │
├─────────────────────────────────────────────────────────────┤
│  Controller（参数绑定 / 校验 / 包装 Result）                  │
├─────────────────────────────────────────────────────────────┤
│  Service 接口 → ServiceImpl（业务规则 / 事务 / 结果组装）      │
├─────────────────────────────────────────────────────────────┤
│  Mapper（MyBatis-Plus / 注解 SQL / XML）                      │
├─────────────────────────────────────────────────────────────┤
│  MySQL（Flyway 管理表结构）    Redis（会话 / 缓存）            │
└─────────────────────────────────────────────────────────────┘
```

包职责：

| 包 | 内容 | 是否可依赖业务模块 |
| --- | --- | --- |
| `common` | `Result`、`PageResult`、`PageQuery`、`ErrorCode`、`BizException`、`GlobalExceptionHandler`、`BaseEntity`、`UserContext`、注解、工具类 | 否 |
| `config` | MyBatis-Plus、Redis、Jackson、异步线程池、Swagger、traceId、MVC、配置属性 | 否 |
| `security` | `JwtTokenProvider`、`AuthInterceptor`、`PasswordConfig` | 否（可依赖 `common`、`config`） |
| `module` | 业务模块，按领域划分，模块内自包含 `controller/service/mapper/entity/dto/vo` | 模块间只通过 Service 接口调用 |

## 2. 请求处理链路

1. `TraceIdFilter`：读取或生成 `X-Trace-Id`，写入 MDC 与响应头，请求结束清理。
2. `AuthInterceptor`：跳过 `OPTIONS` 与 `@NoAuth`；解析 `Authorization: Bearer <token>`；查询 Redis 会话；写入 `UserContext`；按需续期；校验 `@RequireRole`。
3. `Controller`：绑定并校验参数，调用 Service，返回 `Result`。
4. `ServiceImpl`：业务校验（`BizException`）、事务、调用 Mapper、组装 VO。
5. `GlobalExceptionHandler`：捕获 `BizException`、参数校验异常、404/405、重复键与未知异常，统一转换为 `Result`。

## 3. 认证流程

```text
POST /api/auth/login
  ├─ 校验用户名 + BCrypt 密码 + 账号状态
  ├─ 查询角色编码（sys_role + sys_user_role）
  ├─ 生成 jti，写入 Redis: auth:token:{jti} = LoginUser(JSON)，TTL = app.jwt.expire
  ├─ 更新 last_login_time / last_login_ip
  └─ 返回 JWT（subject=userId，jti）+ 用户信息 + expiresIn

后续请求
  ├─ 解析 JWT 获取 jti
  ├─ Redis 查询会话（不存在 → 401）
  ├─ 剩余 TTL < refresh-threshold → 重置为 expire（滑动续期）
  ├─ @RequireRole 校验（失败 → 403）
  └─ UserContext 保存 LoginUser，请求结束清理

POST /api/auth/logout → 删除 Redis 会话，令牌立即失效
```

- JWT 不携带角色，角色变更或禁用用户只需删除/更新 Redis 会话即可生效。
- `app.jwt.secret` 长度必须 ≥ 32 字节（`JwtTokenProvider` 启动时校验）。

## 3.1 多租户流程

```text
POST /api/auth/login { tenantCode, username, password }
  ├─ 查询 sys_tenant（全局表，不参与隔离），校验存在与启用
  ├─ TenantContext.set(tenantId)
  ├─ 在当前租户内校验用户名/密码/角色
  ├─ LoginUser(JSON) 写入 Redis：含 tenantId / tenantCode
  └─ finally 清理 TenantContext

后续请求
  ├─ AuthInterceptor 读取 Redis 会话
  ├─ UserContext.set(loginUser) + TenantContext.set(tenantId)
  ├─ TenantLineInnerInterceptor 自动为 sys_user/sys_role/sys_file 等表追加 tenant_id 条件
  └─ afterCompletion 清理 UserContext 与 TenantContext
```

- 租户管理接口 `/api/system/tenants` 仅 ADMIN 可用；创建租户时临时切换 `TenantContext` 初始化该租户的 ADMIN/USER 角色。
- 自定义 SQL（如 `UserRoleMapper.insertBatch`）显式写入 `tenant_id`；新增全局表需加入 `TenantLineHandlerImpl.IGNORE_TABLES`。

## 4. 数据库设计约定

- 所有业务表继承统一列：`create_by`、`create_time`、`update_by`、`update_time`、`deleted`。
- 主键为 `BIGINT`，由 MyBatis-Plus `ASSIGN_ID`（雪花算法）生成。
- 逻辑删除：`deleted = 1` 表示已删除，MyBatis-Plus 自动在查询/更新中追加条件。
- 表结构由 Flyway 管理：脚本位于 `src/main/resources/db/migration/`，命名 `V{版本}__{描述}.sql`。
- `sys_user_role` 为关联表（联合主键），不继承 `BaseEntity`，通过 `UserRoleMapper` 注解 SQL 操作。

## 5. 横切能力

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 链路追踪 | `TraceIdFilter` + MDC + logback pattern | 响应头 `X-Trace-Id`，`Result.traceId` |
| 审计字段 | `AuditMetaObjectHandler` | 自动填充创建人/时间、更新人/时间，系统操作使用 0 |
| 初始管理员 | `AdminAccountInitializer` | 启动时按 `app.admin`（用户名/密码/昵称/开关）创建管理员并绑定 `ADMIN` 角色，账号已存在则跳过 |
| 异步 | `AsyncConfig`（`asyncExecutor`） | MDC + TTL 透传，拒绝策略 CallerRuns |
| 缓存 | `RedisConfig` + `@EnableCaching` | RedisTemplate：String key + JSON value；`spring.cache` 默认 TTL 10m |
| 邮件 | `MailConfig` + `MailService` | `app.mail.*` 配置 SMTP 与模板；FreeMarker 渲染 `templates/**/*.ftl`；内置验证码模板 `mail/verify-code.ftl` |
| 多租户 | `TenantContext` + `TenantLineHandlerImpl` | 登录按 `tenantCode` 解析租户并写入会话；拦截器每个请求恢复 `TenantContext`；租户插件自动追加 `tenant_id`（`sys_tenant` 除外） |
| 文件 | `FileService` + `FileController` | 本地磁盘存储 `app.file.*`；上传计算 MD5 并秒传去重，表 `sys_file` 记录原始文件信息，提供下载与 MD5 校验 |
| 接口文档 | `OpenApiConfig` + springdoc | `/api/swagger-ui.html`，Bearer JWT |
| 健康检查 | Actuator | `/api/actuator/health`、`/api/actuator/info` |
