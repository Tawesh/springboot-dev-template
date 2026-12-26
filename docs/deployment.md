# 部署指南

## 1. Docker Compose 一键部署

```bash
cp .env.example .env    # 修改 JWT_SECRET、数据库密码等
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

组成：

| 服务 | 镜像 | 端口 | 说明 |
| --- | --- | --- | --- |
| mysql | `mysql:8.4` | `${MYSQL_PORT:-3306}` | 自动创建 `${DB_NAME:-dev_template}` 库 |
| redis | `redis:7-alpine` | `${REDIS_PORT:-6379}` | AOF 持久化 |
| app | 本地 Dockerfile 构建 | `${SERVER_PORT:-13375}` | `prod` profile，等待 MySQL/Redis 健康后启动 |

首次启动时 Flyway 自动执行 `db/migration` 下的脚本（建表 + 种子管理员）。

## 2. 镜像构建

```bash
docker build -t springboot-dev-template:1.0.0 .
docker run -d --name app -p 13375:13375 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST=host.docker.internal -e DB_NAME=dev_template \
  -e DB_USERNAME=root -e DB_PASSWORD=secret \
  -e REDIS_HOST=host.docker.internal \
  -e JWT_SECRET=your-32-bytes-or-longer-secret-key-here \
  springboot-dev-template:1.0.0
```

镜像说明：

- 多阶段构建，运行镜像仅包含 JRE 21 与 `app.jar`；
- 使用非 root 用户 `app` 运行；
- 日志目录 `/app/logs`，可通过挂载卷持久化；
- 通过 `JAVA_OPTS` 调整 JVM 参数（默认 `-XX:MaxRAMPercentage=75.0`）。

## 3. 生产环境变量

| 变量 | 必填 | 示例 | 说明 |
| --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | 是 | `prod` | 生产 profile |
| `DB_HOST` | 是 | `mysql.internal` | MySQL 主机 |
| `DB_PORT` | 否 | `3306` | MySQL 端口 |
| `DB_NAME` | 是 | `prod_db` | 数据库名 |
| `DB_USERNAME` | 是 | `app` | 数据库账号 |
| `DB_PASSWORD` | 是 | `******` | 数据库密码 |
| `REDIS_HOST` | 是 | `redis.internal` | Redis 主机 |
| `REDIS_PORT` | 否 | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | 否 | `******` | Redis 密码 |
| `REDIS_DATABASE` | 否 | `0` | Redis DB |
| `ADMIN_INIT_ENABLED` | 否 | `true` | 是否在启动时自动初始化管理员账号 |
| `ADMIN_USERNAME` | 否 | `admin` | 初始管理员用户名 |
| `ADMIN_PASSWORD` | 否 | `******` | 初始管理员密码（仅账号不存在时生效），**生产必须修改默认值** |
| `ADMIN_NICKNAME` | 否 | `系统管理员` | 初始管理员昵称 |
| `JWT_SECRET` | 是 | 随机 32+ 字节 | **必须替换**，泄露后需立即轮换 |
| `JWT_EXPIRE` | 否 | `2h` | 登录有效期 |
| `SERVER_PORT` | 否 | `13375` | 服务端口 |
| `MAIL_ENABLED` | 否 | `true` | 是否启用邮件服务（默认关闭） |
| `MAIL_HOST` | 否 | `smtp.qq.com` | SMTP 服务器地址 |
| `MAIL_PORT` | 否 | `587` | SMTP 端口 |
| `MAIL_USERNAME` | 否 | `your-email@qq.com` | SMTP 登录账号 |
| `MAIL_PASSWORD` | 否 | `******` | SMTP 授权码（QQ 邮箱非登录密码），**生产务必走环境变量** |
| `MAIL_FROM` | 否 | `your-email@qq.com` | 发件人邮箱，留空回退 `MAIL_USERNAME` |
| `MAIL_FROM_NAME` | 否 | `系统邮件` | 发件人显示名称 |
| `MAIL_STARTTLS` | 否 | `true` | 是否启用 STARTTLS |
| `MAIL_SSL` | 否 | `false` | 是否启用 SSL（465 端口时开启） |
| `MAIL_VERIFY_CODE_SUBJECT` | 否 | `邮箱验证码` | 验证码邮件主题 |
| `MAIL_VERIFY_CODE_EXPIRE_MINUTES` | 否 | `5` | 验证码有效期（分钟） |
| `FILE_ENABLED` | 否 | `true` | 是否启用文件服务 |
| `FILE_STORAGE_PATH` | 否 | `/app/data/files` | 文件本地存储目录（compose 已挂载 `file-data` 命名卷） |
| `LOG_PATH` | 否 | `/app/logs` | 日志目录 |

## 4. 上线检查清单

- [ ] `JWT_SECRET` 已替换为随机值（≥ 32 字节），未写入仓库
- [ ] 数据库账号使用最小权限，密码未硬编码
- [ ] `SPRING_PROFILES_ACTIVE=prod`，`application-prod.yml` 中无默认密码
- [ ] 已通过 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 设置初始管理员（默认 `admin / admin123!`），首次登录后立即修改密码
- [ ] `docker compose ps` 全部 healthy，`/api/actuator/health` 返回 `UP`
- [ ] Swagger UI 是否需要对公网关闭（如需要，可在生产配置中设置 `springdoc.api-docs.enabled=false`、`springdoc.swagger-ui.enabled=false`）
- [ ] 日志目录已挂载并配置轮转（默认单文件 50MB、保留 30 天、总量 2GB）
- [ ] 已配置反向代理/HTTPS，并正确传递 `X-Forwarded-For`、`X-Forwarded-Proto`
- [ ] 数据库已配置备份策略
- [ ] 如需邮件服务：已配置 `MAIL_*` 环境变量并通过 SMTP 实测发送（授权码未写入仓库）
- [ ] 文件存储目录已持久化（`file-data` 卷或对象存储），并纳入备份与容量监控
- [ ] 已修改默认管理员密码；多租户场景按需创建租户并核对租户数据隔离

## 5. 健康检查

```bash
curl http://localhost:13375/api/actuator/health
# {"status":"UP"}
```

Kubernetes 探针建议：

```yaml
livenessProbe:
  httpGet:
    path: /api/actuator/health
    port: 13375
  initialDelaySeconds: 40
  periodSeconds: 15
readinessProbe:
  httpGet:
    path: /api/actuator/health
    port: 13375
  initialDelaySeconds: 20
  periodSeconds: 10
```

## 6. 数据库迁移

- 应用启动时 Flyway 自动执行未应用的迁移脚本；生产环境 `baseline-on-migrate=false`。
- 发布前先在预发环境验证迁移脚本；大表 DDL 需评估锁表时间并选择低峰窗口。
- 禁止在已上线环境修改已执行过的脚本；如需回滚，新增补偿脚本。
