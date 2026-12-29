# AGENTS.md

本文件面向 AI 编程 Agent 与人类协作者，约定本仓库的架构边界、开发流程与验收标准。**开始任何修改前请先读完本文件，并按需阅读 `docs/architecture.md` 与 `docs/conventions.md`。**

## 1. 项目概览

- 技术栈：JDK 21、Spring Boot 3.5.5、MyBatis-Plus 3.5.12、MySQL 8、Redis 7、Flyway、jjwt 0.12.6、springdoc-openapi 2.8.13、Lombok。
- 应用基地址：`server.servlet.context-path=/api`。
- 启动类：`cn.veshu.template.TemplateApplication`（若已执行改名脚本，以实际包名为准）。
- 认证：JWT + Redis 会话；拦截器 `security/AuthInterceptor`。
- 初始管理员：默认 `admin / admin123!`，由 `AdminAccountInitializer` 在启动时按 `app.admin` 配置创建（仅当账号不存在时创建，不覆盖已修改密码）。
- 参考实现：`module/auth`（登录/登出/当前用户）与 `module/system/user`（完整 CRUD）。

## 2. 常用命令

```bash
./mvnw test                 # 单元测试（不依赖 MySQL/Redis）
./mvnw verify               # 编译 + 测试 + 打包，交付前必须通过
./mvnw spring-boot:run      # 本地启动（需 MySQL/Redis）
docker compose up -d --build
```

- 交付前至少运行 `./mvnw verify`；涉及接口/数据库的改动还需说明是否完成了真实环境验证。
- 不要在没有说明的情况下跳过测试或删除测试。

## 3. 目录与分层职责

```text
cn.veshu.template
├── common/     通用能力：Result、PageResult、PageQuery、ErrorCode、BizException、
│               GlobalExceptionHandler、BaseEntity、UserContext、@NoAuth、@RequireRole、工具类
├── config/     基础设施配置：MyBatis-Plus、Redis、Jackson、异步线程池、Swagger、traceId、MVC
├── security/   JWT 签发解析、认证拦截器、BCrypt
└── module/     业务模块（按领域划分，每个模块内自带 controller/service/mapper/entity/dto/vo）
    ├── auth/
    └── system/{user,role}/
```

| 层 | 职责 | 禁止 |
| --- | --- | --- |
| Controller | 参数绑定与校验、调用 Service、包装 `Result`、声明 `@Tag/@Operation` | 写业务逻辑、访问 Mapper、写 SQL、直接返回 Entity |
| Service 接口 | 对外能力声明 | 放实现细节 |
| ServiceImpl | 业务校验、默认值、状态流转、事务、结果组装、调用 Mapper | 直接依赖 `HttpServletRequest`（必要时由 Controller 传入） |
| Mapper | 数据访问；常规 CRUD / 单表条件查询用 `BaseMapper`/`Wrappers`，简单单表 SQL 用注解，复杂 SQL（多表关联、复杂动态条件、聚合统计、联表分页）写 XML | 在 Service 里拼 SQL 字符串；把简单单表查询写成 XML |
| Entity | 表映射，继承 `BaseEntity` | 直接作为接口出入参 |
| DTO / VO | 请求校验 / 响应裁剪 | 在 VO 中暴露密码等敏感字段 |

请求链路：`TraceIdFilter → AuthInterceptor → Controller → Service → Mapper → MySQL/Redis`。

## 4. 新增业务模块的标准步骤

1. **数据库**：在 `src/main/resources/db/migration/` 新增 `V{n}__描述.sql`（如 `V3__create_order.sql`）。表必须包含审计与逻辑删除列（参考 `V1__init_schema.sql`）。**禁止修改已存在的迁移脚本**（除非用户明确要求重建数据库）。
2. **Entity**：`module/<domain>/<biz>/entity/Xxx.java`，继承 `BaseEntity`，加 `@TableName("t_xxx")`；字段与表列一一对应（驼峰自动转下划线）。
3. **Mapper**：`mapper/XxxMapper.java`，`@Mapper` + `extends BaseMapper<Xxx>`。简单单表增删改查直接用 `BaseMapper`/`Wrappers`；简单自定义 SQL 用注解 `@Select/@Insert/@Delete`（参考 `UserRoleMapper`）；**复杂查询（多表关联、复杂动态条件、聚合统计、联表分页）统一写 `src/main/resources/mapper/**/*.xml`**（参考 `RoleMapper.xml`）。XML 中逻辑删除需手写 `deleted = 0`，租户表的 `tenant_id` 由租户插件自动追加。
4. **DTO / VO**：请求对象放 `dto/`，使用 Jakarta Validation 注解并给出中文提示；分页查询继承 `PageQuery`；响应对象放 `vo/`，不要把 Entity 直接返回给前端。
5. **Service**：接口放 `service/`，实现放 `service/impl/`。业务校验抛 `BizException(ErrorCode.XXX)`；写操作加 `@Transactional(rollbackFor = Exception.class)`；只读操作不加事务。
6. **Controller**：`@RestController` + `@RequestMapping("/模块/资源")`，返回 `Result<T>` / `Result<PageResult<T>>`；参数用 `@Valid`；权限用 `@RequireRole`，公开接口用 `@NoAuth`；补充 `@Tag/@Operation` 注解。
7. **测试**：至少为纯逻辑（校验、计算、解析）补单元测试；`./mvnw verify` 必须通过。

## 5. 编码约定（必须遵守）

- **统一响应**：所有接口返回 `Result<T>`；HTTP 状态码统一 200，业务码见 `ErrorCode`（0 成功，400/401/403/404/409/500 通用，1xxx 业务分段）。新增业务错误码时按模块分段追加到 `ErrorCode`。
- **异常**：业务失败抛 `BizException`，禁止 `throw new RuntimeException("提示")`；禁止把异常吞掉不记录。
- **参数校验**：在 DTO 上用 `@NotBlank/@NotNull/@Size/@Pattern/@Email/@Min/@Max`，Controller 上加 `@Valid`；业务规则校验（唯一性、状态流转、存在性）放 Service。
- **持久化**：优先 MyBatis-Plus（`Wrappers.lambdaQuery()` 等），禁止在 Controller/ServiceImpl 中直接使用 JDBC；禁止无 `WHERE` 的全表更新/删除（已被 `BlockAttackInnerInterceptor` 拦截）；逻辑删除字段为 `deleted`。
- **SQL 编写约束**：简单单表查询与常规 CRUD 一律使用 MyBatis-Plus 封装（`BaseMapper`/`Wrappers`），不要写成 XML；只有多表关联、复杂动态条件、聚合统计、联表分页等复杂查询才使用 `mapper/**/*.xml`，且 XML 中必须手写 `deleted = 0`。
- **审计字段**：`create_by/create_time/update_by/update_time` 由 `AuditMetaObjectHandler` 自动填充；当前操作人用 `UserContext.getUserId()`。
- **主键与 JSON**：主键使用 MyBatis-Plus 雪花 ID（`ASSIGN_ID`）；Jackson 将 `Long` 序列化为字符串，避免前端精度丢失；`LocalDateTime` 统一 `yyyy-MM-dd HH:mm:ss`。
- **密码**：只能通过 `PasswordEncoder`（BCrypt）加密存储，任何响应不得包含密码字段。
- **日志**：使用 `@Slf4j`，异常日志带上下文；不要打印密码、token、完整身份证等敏感信息；`traceId` 已在 MDC 中，logback 会自动输出。
- **异步**：需要异步执行时使用 `@Async("asyncExecutor")`，线程池已处理 MDC 与 TTL 透传；不要自行 `new Thread()`。
- **配置**：新增配置项放 `application.yml` 的 `app.*` 下，并用 `@ConfigurationProperties` 绑定；密钥、密码只通过环境变量注入，禁止硬编码。
- **注释与文档**：新增公共类/接口写简洁 Javadoc；接口补充 Swagger 注解。

## 6. 认证与权限约定

- 初始管理员：`config/AdminAccountInitializer` 启动时读取 `AdminProperties`（`app.admin.*`），账号不存在才创建并绑定 `ADMIN` 角色；内置管理员账号禁止删除与禁用（`UserServiceImpl` 校验）。
- 登录态：`POST /api/auth/login` → JWT（subject=userId，jti）+ Redis `auth:token:{jti}`（`LoginUser` JSON）。
- 拦截器：`security/AuthInterceptor` 对未标注 `@NoAuth` 的 HandlerMethod 强制校验；请求结束清理 `UserContext`。
- 角色校验：`@RequireRole("ADMIN")`，支持 `requireAll = true`；角色编码存于 `sys_role.role_code`。
- 放行公开接口：优先使用 `@NoAuth`；不要随意扩大 `WebMvcConfig` 的排除列表。
- 新接口默认需要登录；仅登录、验证码、健康检查等明确场景使用 `@NoAuth`。

## 7. 测试与验收

- 运行 `./mvnw verify`，确保编译、单元测试、打包全部通过。
- 单元测试不依赖外部 MySQL/Redis（参考 `JwtTokenProviderTest`、`ResultTest`、`AdminAccountInitializerTest`）。
- 修改管理员初始化或登录逻辑时，同步更新 `AdminAccountInitializerTest`、`application.yml` 的 `app.admin` 默认值与 README 的默认账号说明。
- 无法运行真实环境（MySQL/Redis）验证时，必须在交付说明中写明未验证项与风险。

## 8. 禁止事项

- 禁止修改已执行过的 Flyway 脚本（`V1__`、`V2__`…）；数据库变更一律新增版本脚本。
- 禁止在 Controller 中写业务逻辑或直接调用 Mapper。
- 禁止将 Entity 直接作为接口返回或接收对象。
- 禁止明文存储/返回密码，禁止在仓库提交 `.env`、密钥、真实生产配置。
- 禁止绕过 `Result`/`BizException`/全局异常处理器。
- 禁止删除或弱化已有测试来让构建通过。
- 禁止在未确认需求时大范围重构公共包或改动既有接口契约。

## 9. 需求变更时的沟通

- 若需求涉及新增中间件、修改认证方案、拆分多模块或变更接口契约，先说明方案与影响范围。
- 若发现现有代码与本文档约定冲突，以用户明确要求为准，并在交付说明中指出差异。
