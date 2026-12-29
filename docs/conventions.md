# 开发规范

## 1. 命名与包结构

- 包名小写，业务模块按 `module.<domain>.<biz>` 划分，例如 `module.system.user`。
- 模块内固定结构：`controller`、`service`、`service.impl`、`mapper`、`entity`、`dto`、`vo`。
- 类名：`XxxController`、`XxxService`、`XxxServiceImpl`、`XxxMapper`、`Xxx`（Entity）、`XxxCreateRequest`、`XxxUpdateRequest`、`XxxQuery`、`XxxVO`。
- 对象转换：模块内放 `convert/XxxConverter`（MapStruct `@Mapper(componentModel = "spring")`），Entity/DTO/VO 转换优先使用 Converter，复杂业务加工仍写在 Service 中。
- 表名：`sys_` 前缀用于系统表；业务表使用小写下划线，如 `t_order`、`biz_order_item`。
- 多租户：所有租户业务表必须包含 `tenant_id BIGINT NOT NULL DEFAULT 1` 并建立以 `tenant_id` 开头的索引；实体类不声明 `tenantId`（由 MyBatis-Plus 租户插件自动处理）；全局表（如 `sys_tenant`）需加入 `TenantLineHandlerImpl.IGNORE_TABLES`；跨租户写入需临时切换 `TenantContext`，自定义批量 SQL 必须显式写入 `tenant_id`。
- 列名：小写下划线；Java 字段驼峰，由 MyBatis-Plus 自动映射。

## 2. 接口规范

- 路径：`/模块/资源`（应用已配置 `/api` 上下文），如 `/system/users`、`/system/users/{id}`。
- 分页：`GET /xxx/page?pageNum=1&pageSize=10&...`，查询对象继承 `PageQuery`（pageSize 上限 200）。
- 响应：统一 `Result<T>`；分页统一 `Result<PageResult<T>>`。
- HTTP 状态码统一 200，业务码见 `ErrorCode`：`0` 成功，`400` 参数错误，`401` 未登录/过期，`403` 无权限，`404` 不存在，`409` 冲突，`500` 系统异常，`1xxx` 业务错误按模块分段。
- 接口文档：Controller 使用 `@Tag`，方法使用 `@Operation(summary = "...")`，DTO/VO 字段使用 `@Schema`。
- 公开接口标注 `@NoAuth`；需要角色时标注 `@RequireRole("ADMIN")`（类或方法级，`requireAll` 控制“且/或”）。

## 3. 参数校验

- 请求 DTO 使用 Jakarta Validation 注解，message 使用中文。
- Controller 参数加 `@Valid`；分页查询对象作为 `@ModelAttribute` 绑定（无需 `@RequestBody`）。
- 业务规则校验（唯一性、存在性、状态流转、越权）在 Service 中完成并抛 `BizException`。
- 更新接口约定：`null` 表示不修改（如 `status`、`roleIds`），空字符串表示清空可空文本字段（如 `email`、`phone`、`remark`）。

## 4. 异常处理

- 业务失败：`throw new BizException(ErrorCode.USER_NOT_FOUND)` 或 `new BizException("提示")`。
- 新增错误码：在 `ErrorCode` 中按模块分段追加，禁止使用魔法数字。
- 禁止在 Controller 中 `try/catch` 吞异常；未知异常由 `GlobalExceptionHandler` 记录日志并返回 500。
- 对外响应不暴露异常堆栈与 SQL 细节。

## 5. 持久层

- **SQL 编写约束**：简单单表查询与常规 CRUD 一律使用 MyBatis-Plus 封装（`BaseMapper`、`Wrappers.lambdaQuery()`、`Wrappers.lambdaUpdate()`），禁止把简单单表查询写成 XML；仅多表关联、复杂动态条件、聚合统计、联表分页等复杂查询使用 `src/main/resources/mapper/**/*.xml`。
- 简单单表自定义 SQL 可用 Mapper 注解（`@Select/@Insert/@Update/@Delete`）；复杂查询 XML 示例见 `mapper/system/RoleMapper.xml`（`mybatis-plus.mapper-locations: classpath*:/mapper/**/*.xml`）。
- XML 自定义 SQL 注意事项：逻辑删除不会自动追加，需手写 `deleted = 0`；租户表租户插件会自动追加 `tenant_id` 条件，若手写 `tenant_id` 条件请使用 `TenantContext.getTenantId()` 传参，避免重复/冲突；XML 文件名与 `namespace` 需对应 Mapper 接口全限定名。
- 禁止在 Controller/ServiceImpl 中编写 SQL 或使用 JDBC。
- 禁止无 `WHERE` 条件的更新/删除（`BlockAttackInnerInterceptor` 已拦截）。
- 逻辑删除：查询自动过滤 `deleted = 1`；物理删除仅用于关联表（如 `sys_user_role`）。
- 事务：写操作在 Service 方法加 `@Transactional(rollbackFor = Exception.class)`；只读不加事务；避免大事务与事务内远程调用。
- 审计字段由框架填充，不要手工设置 `createTime/updateTime/createBy/updateBy`。

## 6. 安全

- 密码只存 BCrypt 密文；DTO/VO 不得包含密码字段（`SysUser.password` 已加 `@JsonIgnore` 且不映射到 VO）。
- JWT 密钥、数据库密码、Redis 密码通过环境变量注入；禁止提交 `.env` 或真实密钥。
- 返回给前端的用户对象使用 VO，不直接返回 Entity。
- 不信任前端传入的 `createBy/updateBy` 等审计字段；操作人从 `UserContext` 获取。
- 对外暴露的接口需评估是否需要 `@RequireRole` 或数据权限过滤。

## 7. 日志

- 使用 `@Slf4j`；异常日志必须带上下文（ID、关键参数），但不得输出密码、token、密钥。
- `traceId` 已在 MDC 中，日志模板自动包含，无需手动拼接。
- 使用参数化日志：`log.info("user created, id={}", id)`。

## 8. 数据库变更

- 所有 DDL/DML 变更通过 Flyway 脚本：`V{递增版本}__{描述}.sql`。
- 已执行过的脚本不可修改；需要修正时新增更高版本脚本。
- 新表必须包含 `BaseEntity` 对应的审计列与逻辑删除列，并建立常用查询索引。
- 种子数据放独立版本脚本；初始管理员账号由 `AdminAccountInitializer` 按 `app.admin` 配置创建，密码经 BCrypt 加密，禁止在 SQL 中写入明文密码。

## 9. 测试

- 单元测试放 `src/test/java`，与主代码同包；不依赖 MySQL/Redis。
- 至少覆盖：参数/业务校验、关键计算、JWT/工具类、种子数据一致性。
- 涉及数据库/接口的改动，在交付说明中写明是否完成真实环境验证及未验证项。
- 交付前执行 `./mvnw verify`。
