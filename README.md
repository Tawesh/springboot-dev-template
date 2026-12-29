# Spring Boot Dev Template

企业级 Spring Boot 后端开发模板，面向「拉取即可快速二开」：分层架构、统一响应与异常处理、JWT + Redis 登录态、MyBatis-Plus、Flyway、Swagger、Docker 与 CI 均已就绪，并附带一套可运行的「认证 + 用户管理」参考实现。

> 给 AI Agent 的协作约定见 [AGENTS.md](AGENTS.md)；架构与编码规范见 [docs/architecture.md](docs/architecture.md) 与 [docs/conventions.md](docs/conventions.md)。

## 特性

- **企业级分层**：`common` / `config` / `security` / `module` 四层，模块内按 `controller → service → mapper → entity` + `dto` / `vo` 组织
- **统一响应**：`Result<T>`（业务码 + traceId）与 `PageResult<T>`，全局异常处理
- **认证授权**：JWT（jjwt 0.12）+ Redis 会话（支持服务端主动失效与自动续期）、`@NoAuth`、`@RequireRole`
- **邮件服务**：`JavaMailSender`（SMTP）+ FreeMarker HTML 模板，内置验证码邮件模板与 `MailService`，配置集中在 `app.mail.*`
- **多租户**：共享库 + `tenant_id`，MyBatis-Plus `TenantLineInnerInterceptor` 自动隔离；登录传 `tenantCode` 并绑定 Redis 会话；内置默认租户与租户管理接口
- **统一文件服务**：上传自动计算 MD5、同租户同 MD5 秒传、记录原始文件名/大小/类型/存储路径，支持下载、MD5 校验与删除
- **持久层**：MyBatis-Plus（分页、乐观锁、防全表更新、逻辑删除、审计字段自动填充）+ Flyway 版本化建表与种子数据
- **工程化**：traceId 链路追踪、异步线程池（MDC + TTL 透传）、Swagger UI、Actuator、logback 滚动日志
- **交付**：多阶段 Dockerfile、docker-compose（MySQL + Redis + App）、GitHub Actions CI
- **二次开发**：`scripts/init-project.ps1|sh` 一键改包名/项目名/启动类；内置用户 CRUD 参考实现

## 技术栈

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | LTS |
| Spring Boot | 3.5.5 | Web / Validation / AOP / Actuator |
| MyBatis-Plus | 3.5.12 | 含 `mybatis-plus-jsqlparser` |
| MySQL | 8.x | 驱动 `mysql-connector-j` |
| Redis | 7.x | 登录会话与缓存 |
| Flyway | Spring Boot 管理 | 数据库版本迁移 |
| jjwt | 0.12.6 | JWT 签发与解析 |
| springdoc-openapi | 2.8.13 | Swagger UI / OpenAPI 3 |
| MapStruct | 1.6.3 | DTO/VO/Entity 编译期对象映射（搭配 Lombok binding） |
| Lombok | Spring Boot 管理 | 减少样板代码 |

## 目录结构

```text
springboot-dev-template
├── .github/workflows/ci.yml          # CI：mvn verify
├── docs/                             # 架构、规范、部署文档与 HTTP 样例
├── scripts/                          # 二次开发改名脚本
├── src/main/java/cn/veshu/template/
│   ├── TemplateApplication.java      # 启动类
│   ├── common/                       # 通用能力（与业务无关）
│   │   ├── annotation/               # @NoAuth、@RequireRole
│   │   ├── api/                      # Result、PageResult、PageQuery
│   │   ├── constant/                 # 常量
│   │   ├── context/                  # LoginUser、UserContext
│   │   ├── entity/                   # BaseEntity
│   │   ├── enums/                    # 通用枚举
│   │   ├── exception/                # ErrorCode、BizException、全局异常处理
│   │   └── util/                     # JsonUtils、ServletUtils
│   ├── config/                       # 基础设施配置
│   │   ├── properties/               # JwtProperties、CorsProperties、MailProperties
│   │   ├── MailConfig.java           # 邮件发送器与 FreeMarker 模板引擎
│   │   ├── MybatisPlusConfig.java    # 分页/乐观锁/防全表攻击
│   │   ├── AuditMetaObjectHandler.java
│   │   ├── RedisConfig.java
│   │   ├── JacksonConfig.java        # Long→String、时间格式
│   │   ├── AsyncConfig.java          # 异步线程池
│   │   ├── OpenApiConfig.java
│   │   ├── TraceIdFilter.java
│   │   └── WebMvcConfig.java         # 拦截器与 CORS
│   ├── security/                     # JWT、认证拦截器、密码加密
│   └── module/                       # 业务模块（按领域划分）
│       ├── auth/                     # 登录/登出/当前用户
│       ├── mail/                     # 邮件服务（模板发送、验证码邮件）
│       ├── file/                     # 统一文件服务（上传/MD5/下载/删除）
│       └── system/
│           ├── user/                 # 用户 CRUD（参考实现，convert/UserConverter 为 MapStruct 示例）
│           ├── role/                 # 角色实体与 Mapper
│           └── tenant/               # 租户管理（sys_tenant）
├── src/main/resources/
│   ├── application.yml               # 公共配置
│   ├── application-dev.yml           # 本地开发
│   ├── application-prod.yml          # 生产（全部走环境变量）
│   ├── templates/mail/verify-code.ftl # 邮件 HTML 模板（FreeMarker）
│   ├── mapper/system/RoleMapper.xml  # 复杂查询 Mapper XML 示例
│   ├── logback-spring.xml
│   ├── banner.txt
│   └── db/migration/                 # Flyway 脚本（V1__、V2__、V3__…，V3 含租户与文件表）
├── src/test/java                     # 单元测试
├── Dockerfile / docker-compose.yml
├── .env.example
├── AGENTS.md / README.md
└── pom.xml
```

## 快速开始

### 环境要求

- JDK 21、Maven 3.9+（或直接使用 `./mvnw`）
- MySQL 8.x、Redis 7.x（可用 Docker Compose 一键启动）

### 方式一：Docker Compose（推荐）

```bash
cp .env.example .env          # 可按需修改端口与密码
docker compose up -d --build
```

启动后访问：

- 接口基地址：`http://localhost:13375/api`
- Swagger UI：`http://localhost:13375/api/swagger-ui.html`
- 健康检查：`http://localhost:13375/api/actuator/health`

### 方式二：本地开发

1. 准备数据库（Flyway 会自动建表与初始化数据）：

```sql
CREATE DATABASE dev_template DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

2. 启动 MySQL 与 Redis（默认连接 `localhost:3306` / `localhost:6379`，账号 `root/root`，可用环境变量覆盖，见下表）。

3. 启动应用：

```bash
./mvnw spring-boot:run
# 或
./mvnw -DskipTests package && java -jar target/app.jar
```

4. 默认管理员账号：`admin / admin123!`（**首次登录后请立即修改密码**）。
   管理员账号由 `AdminAccountInitializer` 在启动时按 `app.admin` 配置创建（仅当账号不存在时创建），可通过 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 环境变量覆盖默认值。

### 接口验证

```bash
# 登录
curl -X POST http://localhost:13375/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123!"}'

# 使用返回的 token 查询用户分页
curl "http://localhost:13375/api/system/users/page?pageNum=1&pageSize=10" \
  -H "Authorization: Bearer <token>"
```

成功响应示例：

```json
{
  "code": 0,
  "message": "操作成功",
  "data": {
    "records": [],
    "total": 1,
    "pageNum": 1,
    "pageSize": 10,
    "pages": 1
  },
  "timestamp": "1766300000000",
  "traceId": "3f2c9b1a0d7e4c5f8a6b1c2d3e4f5a6b"
}
```

> 所有接口 HTTP 状态码统一为 200，业务结果通过 `code` 判断：`0` 成功，非 `0` 失败。更多请求样例见 [docs/http/api.http](docs/http/api.http)。

## 配置说明

公共配置位于 `src/main/resources/application.yml`，`dev` / `prod` 通过环境变量注入：

| 环境变量 | 默认值（dev） | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `13375` | 服务端口 |
| `SPRING_PROFILES_ACTIVE` | `dev` | 激活的 profile |
| `DB_HOST` | `localhost` | MySQL 主机 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `dev_template` | 数据库名 |
| `DB_USERNAME` | `root` | 数据库用户 |
| `DB_PASSWORD` | `root` | 数据库密码（prod 必填） |
| `REDIS_HOST` | `localhost` | Redis 主机（prod 必填） |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `REDIS_DATABASE` | `0` | Redis DB 序号 |
| `ADMIN_INIT_ENABLED` | `true` | 是否在启动时自动初始化管理员账号 |
| `ADMIN_USERNAME` | `admin` | 初始管理员用户名 |
| `ADMIN_PASSWORD` | `admin123!` | 初始管理员密码（仅首次创建时生效） |
| `ADMIN_NICKNAME` | `系统管理员` | 初始管理员昵称 |
| `JWT_SECRET` | 开发默认值 | 至少 32 字节，**生产必须替换** |
| `JWT_EXPIRE` | `2h` | 登录有效期（同时作为 Redis 会话 TTL） |
| `MAIL_ENABLED` | `false` | 是否启用邮件服务（配置 SMTP 后开启） |
| `MAIL_HOST` | `smtp.qq.com` | SMTP 服务器地址 |
| `MAIL_PORT` | `587` | SMTP 端口（STARTTLS 用 587，SSL 用 465） |
| `MAIL_USERNAME` | 空 | SMTP 登录账号 |
| `MAIL_PASSWORD` | 空 | SMTP 授权码（QQ 邮箱为授权码，不是登录密码，**生产必须走环境变量**） |
| `MAIL_FROM` | 空（回退 `MAIL_USERNAME`） | 发件人邮箱 |
| `MAIL_FROM_NAME` | `系统邮件` | 发件人显示名称 |
| `MAIL_STARTTLS` | `true` | 是否启用 STARTTLS |
| `MAIL_SSL` | `false` | 是否启用 SSL |
| `MAIL_VERIFY_CODE_SUBJECT` | `邮箱验证码` | 验证码邮件主题 |
| `MAIL_VERIFY_CODE_EXPIRE_MINUTES` | `5` | 验证码有效期（分钟），传给模板 `expireMinutes` |
| `FILE_ENABLED` | `true` | 是否启用文件服务 |
| `FILE_STORAGE_PATH` | `./data/files` | 本地文件存储根目录（Docker 中为 `/app/data/files`） |
| `LOG_PATH` | `logs` | 日志目录 |

## 认证与权限

0. 应用启动时，`AdminAccountInitializer` 根据 `app.admin` 配置（`application.yml` 中可直接修改）检查管理员账号；不存在则创建并绑定 `ADMIN` 角色，已存在则跳过（不会重置已修改的密码）。
1. `POST /api/auth/login` 校验账号密码（BCrypt），生成 `jti` 并签发 JWT，同时将 `LoginUser` 写入 Redis：`auth:token:{jti}`，TTL 为 `app.jwt.expire`。
2. 后续请求携带 `Authorization: Bearer <token>`，`AuthInterceptor` 解析 JWT → 查询 Redis 会话 → 写入 `UserContext` → 校验 `@RequireRole`。
3. 会话剩余有效期低于 `refresh-threshold` 时自动续期；`POST /api/auth/logout` 删除 Redis 会话，令牌立即失效。
4. 放行方式：标注 `@NoAuth` 或在 `WebMvcConfig` 的排除列表中配置。
5. 角色来自 `sys_role` + `sys_user_role`，登录时写入会话；`@RequireRole("ADMIN")` 可标注在类或方法上。

## 多租户

- 隔离方案：共享数据库 + 各表 `tenant_id`，由 MyBatis-Plus `TenantLineInnerInterceptor` 自动在查询/更新/删除追加租户条件、插入自动写入 `tenant_id`；`sys_tenant` 为全局表（不参与隔离）。
- 内置默认租户：`id = 1`、`tenant_code = default`，历史数据与未传 `tenantCode` 的登录默认归属该租户。
- 登录绑定：`POST /api/auth/login` 传入 `tenantCode`（可省略，默认 `default`），校验租户存在且启用后按「租户 + 用户名」查询用户，租户信息写入 Redis 会话；后续请求由拦截器自动恢复租户上下文，`/auth/me` 与登录响应会返回 `tenantId` / `tenantCode`。
- 租户隔离范围：`sys_user`、`sys_role`、`sys_user_role`、`sys_file` 以及后续新增业务表（建表时加 `tenant_id BIGINT NOT NULL DEFAULT 1` 即可自动生效）。
- 租户管理：`/api/system/tenants`（仅 `ADMIN`）提供分页/详情/创建/更新/启停/删除；创建租户时自动初始化该租户的 `ADMIN`、`USER` 内置角色；默认租户不可禁用、不可删除。
- 代码中使用当前租户：`TenantContext.getTenantId()`；实体类无需声明 `tenantId` 字段（由插件写入），自定义批量插入 SQL 需显式带 `tenant_id`（参考 `UserRoleMapper.insertBatch`）。

## 统一文件服务

表 `sys_file` 记录原始文件名、存储文件名、相对路径、扩展名、MIME 类型、大小、MD5、存储类型与审计字段，位于 Flyway 脚本 `V3__multi_tenant_and_file.sql`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/files/upload` | 表单字段 `file` 上传；边写临时文件边计算 MD5，同租户同 MD5 复用已有记录（秒传），返回文件信息 |
| GET | `/api/files/{id}` | 文件详情 |
| GET | `/api/files/check?md5=xxx` | 按 MD5 查询可复用文件（不存在时 `data` 为 null） |
| GET | `/api/files/{id}/md5` | 重新计算存储文件 MD5 并与入库值比对，返回 `matched` |
| GET | `/api/files/{id}/download` | 下载文件（`Content-Disposition` 保留原始文件名） |
| DELETE | `/api/files/{id}` | 删除文件（仅上传者或 `ADMIN`） |

- 存储路径：`${app.file.storage-path}/tenant/{tenantId}/{yyyy}/{MM}/{dd}/{md5}.{ext}`；路径会做根目录越界校验，文件名做安全清理。
- 上传大小限制沿用 `spring.servlet.multipart.max-file-size`（默认 20MB），超限返回 400 业务码提示。
- 业务表引用文件时建议保存 `sys_file.id` 与 `md5`。

## 邮件服务与模板

邮件能力由 `app.mail.*`（`MailProperties`）统一配置，模板位于 `src/main/resources/templates/`（根路径可通过 `app.mail.template-loader-path` 调整）。

### 1. 开启 SMTP（以 QQ 邮箱为例）

1. 登录 QQ 邮箱 → 设置 → 账户 → 开启「POP3/SMTP 服务」，获取 **授权码**；
2. 设置环境变量（或写入 `.env`）：

```bash
MAIL_ENABLED=true
MAIL_HOST=smtp.qq.com
MAIL_PORT=587
MAIL_USERNAME=your-email@qq.com
MAIL_PASSWORD=your-smtp-auth-code
MAIL_FROM=your-email@qq.com
```

3. 若使用 465 端口，将 `MAIL_PORT` 改为 `465` 并设置 `MAIL_SSL=true`、`MAIL_STARTTLS=false`。

### 2. 发送邮件

```java
@RequiredArgsConstructor
@Service
public class DemoService {

    private final MailService mailService;

    public void sendCode(String email, String code) {
        // 内置模板 templates/mail/verify-code.ftl，自动传入 code 与 expireMinutes
        mailService.sendVerifyCode(email, code);
    }

    public void sendCustom(String email) {
        // 自定义模板：模板位于 templates/<templateName>.ftl，变量以 Map 传入
        mailService.sendTemplate(email, "通知", "mail/custom",
                Map.of("title", "系统通知", "content", "内容"));
    }
}
```

- 内置模板变量：`code`（验证码，已做 HTML 转义）、`expireMinutes`（有效期分钟数）。
- 发送前会校验：开关 `app.mail.enabled`、发件账号、收件人格式；模板缺失或渲染失败抛 `MAIL_TEMPLATE_RENDER_ERROR`，SMTP 异常抛 `MAIL_SEND_FAILED` 并记录日志（邮箱已脱敏）。
- 对应错误码：`2001` 邮件服务未启用、`2002` 未配置发件账号、`2003` 模板渲染失败、`2004` 邮件发送失败。
- 提示：`MailService` 为同步发送；注册/找回密码等接口若需避免阻塞，可在业务层用 `@Async("asyncExecutor")` 或消息队列异步调用。

## 二次开发

### 1. 一键改名为业务工程

```powershell
# Windows PowerShell（在仓库根目录执行）
.\scripts\init-project.ps1 -ProjectName mes-core -Package com.acme.mes -ResetGit
```

```bash
# macOS / Linux / Git Bash
./scripts/init-project.sh mes-core com.acme.mes
```

脚本会同步修改：源码目录与包名、启动类名、`pom.xml` 的 groupId/artifactId/version/name/description、`spring.application.name`、README/AGENTS 等文本，并可选清理 Git 历史。之后执行 `mvn verify` 确认。

### 2. 新增一个业务模块

以 `module/order` 为例：

1. 在 `src/main/resources/db/migration/` 新增 `V3__create_order.sql`（不要修改已执行过的脚本）。
2. 创建 `module/order/entity/Order.java`（继承 `BaseEntity`，使用 `@TableName`）。
3. 创建 `mapper/OrderMapper.java`（继承 `BaseMapper<Order>`，加 `@Mapper`）。**SQL 约束：简单单表查询与 CRUD 直接用 MyBatis-Plus 的 `BaseMapper/Wrappers`；复杂查询（多表关联、复杂动态条件、聚合统计、联表分页）放 `resources/mapper/**/*.xml`**（已通过 `mybatis-plus.mapper-locations` 扫描，示例见 `resources/mapper/system/RoleMapper.xml`；XML 中需手写 `deleted = 0`，租户条件由租户插件自动追加）。
4. 创建 `dto/`（请求对象 + 校验注解）、`vo/`（响应对象）、继承 `PageQuery` 的查询对象。
5. 创建 `service/OrderService.java` 与 `service/impl/OrderServiceImpl.java`（业务校验、事务、结果组装都在这里）。
6. 创建 `controller/OrderController.java`（只做参数绑定、调用 Service、包装 `Result`），按需加 `@RequireRole`。
7. 补充单元测试并执行 `mvn verify`。

详细规范见 [docs/conventions.md](docs/conventions.md)。

### 3. 常用命令

```bash
./mvnw test                 # 单元测试
./mvnw verify               # 编译 + 测试 + 打包（CI 同款）
./mvnw spring-boot:run      # 本地启动
./mvnw -DskipTests package  # 仅打包，产物 target/app.jar
docker compose up -d --build
```

## 文档

- [AGENTS.md](AGENTS.md)：AI Agent 协作说明（必读）
- [docs/architecture.md](docs/architecture.md)：分层架构、请求链路与认证流程
- [docs/conventions.md](docs/conventions.md)：编码、接口、数据库与测试规范
- [docs/deployment.md](docs/deployment.md)：Docker 部署、环境变量与上线检查清单
- [docs/http/api.http](docs/http/api.http)：可直接执行的接口请求样例
