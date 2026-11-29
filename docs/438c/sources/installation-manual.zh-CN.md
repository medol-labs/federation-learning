# 联邦学习平台（Federation Learning Platform） 安装部署手册

<!-- em:section id="document.changeLog" -->
## 变更记录

| 版本 | 日期 | 变更说明 | 作者 |
| --- | --- | --- | --- |
| V0.1.0 | 2026-08-23 | 初始发布 | MEDOL |

## 一、系统说明/FLP-DOC-SD

本手册说明如何将 联邦学习平台（Federation Learning Platform） 从未安装状态部署到可正常运行并通过验证的状态。文档重点说明装什么、装在哪里、依赖什么、怎么配置、怎么启动、怎么验证以及失败时如何处理。

| 项目 | 内容 |
| --- | --- |
| 系统名称 | 联邦学习平台（Federation Learning Platform） |
| 软件版本 | V0.1.0 |
| 手册版本 | V0.1.0 |
| 发布日期 | 2026-08-23 |
| 适用部署方式 | 单机、Docker Compose 或 Kubernetes 部署；正式发布前确认最终交付方式。 |
| 目标读者 | 系统管理员、实施工程师和运维人员。 |
| 前置知识 | 具备基础 Linux、数据库、网络、证书和容器运行时操作知识。 |

## 二、部署架构/FLP-DOC-DA

### 2.1 系统组件/FLP-DOC-SC

| 组件 | 安装位置 | 说明 |
| --- | --- | --- |
| Web 前端 / 反向代理 | Web 或边缘节点 | 提供浏览器访问、静态资源、反向代理规则和入口路由。 |
| 后端 API 服务 | 应用节点 | 提供 API、命令处理、校验、业务编排和集成调用。 |
| 数据库 / 事件存储（umadb） | umadb 数据库节点或托管数据库 | 统一使用 umadb 存储事件、业务状态、配置数据和 Read Model 查询数据。 |
| 对象/文件存储 | 存储服务或挂载卷 | 存储上传文件、临时暂存文件和生成制品。 |
| 中间件 / 调度 / 消息通道 | 中间件节点或托管服务 | 支撑异步任务、定时任务、重试和集成通道。 |
| Runtime Agent | 运行时节点 | 连接运行节点与平台，报告运行状态或执行结果。 |
| 外部系统 | 外部网络或托管服务 | 安装验证前必须确认可访问的外部依赖。 |

### 2.2 部署拓扑/FLP-DOC-DT

```mermaid
flowchart TB
  User["用户浏览器"]
  Web["Web 前端 / 反向代理"]
  Api["后端 API 服务"]
  Db["数据库 / 事件存储（umadb）"]
  Storage["对象/文件存储"]
  Middleware["中间件 / 调度 / 消息通道"]
  Agent["Runtime Agent"]
  External["外部系统"]
  User --> Web
  Web --> Api
  Api --> Db
  Api --> Storage
  Api --> Middleware
  Agent --> Api
  Api --> External
```

### 2.3 组件依赖/FLP-DOC-CD

| 来源组件 | 目标组件 | 关系 |
| --- | --- | --- |
| Web 前端 / 反向代理 | 后端 API 服务 | 转发 API 流量和认证/会话请求。 |
| 后端 API 服务 | 数据库 / 事件存储（umadb） | 写入事件存储，并读写持久化业务数据和查询数据。 |
| 后端 API 服务 | 对象/文件存储 | 读写上传文件或生成制品。 |
| 后端 API 服务 | 中间件 / 调度 / 消息通道 | 发布任务、消费消息并执行定时工作。 |
| Runtime Agent | 后端 API 服务 | Runtime Agent 主动发起控制面或状态上报通信。 |
| 后端 API 服务 | 安全聚合提供程序（Secure Aggregation Provider） | Training Round -> Secure Aggregation Service |
| 后端 API 服务 | 参与者轮次运行时（Participant Round Runtime） | Training Round -> Runtime Agent |
| 后端 API 服务 | 聚合节点运行时（Aggregation Node Runtime） | Training Round -> Aggregation Runtime |
| 后端 API 服务 | 轮次运行时引擎（Round Runtime Engine） | Round Execution -> Runtime Engine |
| 后端 API 服务 | 轮次运行时引擎观察（Round Runtime Engine Observation） | Round Execution -> Runtime Engine |
| 后端 API 服务 | 已重试轮次运行时引擎（Retried Round Runtime Engine） | Round Execution -> Runtime Engine |
| 后端 API 服务 | 已重试轮次运行时引擎观察（Retried Round Runtime Engine Observation） | Round Execution -> Runtime Engine |
| 后端 API 服务 | 运行时失败已重试轮次运行时引擎（Runtime Failure Retried Round Runtime Engine） | Round Execution -> Runtime Engine |

## 三、环境要求/FLP-DOC-ER

### 3.1 硬件要求/FLP-DOC-HR

| 资源 | 最低要求 | 测试环境推荐 | 生产环境推荐 |
| --- | --- | --- | --- |
| CPU | 4 Core | 4-8 Core | 8 Core+ |
| RAM | 8 GB | 16 GB | 32 GB+ |
| Disk | 50 GB | 100 GB SSD | 200 GB SSD+ |
| 架构 | x86_64 / ARM64 | x86_64 / ARM64 | x86_64 / ARM64 |
| 操作系统 | Linux，发行版和版本以交付包要求为准 | Linux，发行版和版本以交付包要求为准 | Linux，发行版和版本以交付包要求为准 |

### 3.2 软件依赖/FLP-DOC-SECTION

| 软件 | 支持版本 | 说明 |
| --- | --- | --- |
| Container Runtime | Docker 27+ / Podman | 使用交付安装包要求的容器运行时。 |
| Database | PostgreSQL 16 or compatible managed database (umadb) | 确认数据库是随包部署还是外置托管。 |
| JDK | 21 | 后端为 JVM 包时需要。 |
| Node.js | 22+ | Node 安装工具或前端构建任务需要。 |
| Browser | Latest Chrome / Edge / Firefox | 管理员和用户访问控制台需要。 |
| NTP | 已启用 | 分布式部署、审计和令牌校验需要。 |

## 四、网络与端口/FLP-DOC-NP

| 来源 | 目标 | 端口 | 协议 | 用途 |
| --- | --- | --- | --- | --- |
| 用户 / 管理员 | Web 前端 / 反向代理 | 443 | HTTPS | Web 访问 |
| 管理员工作站 | 服务器 | 22 | SSH | 运维和安装 |
| Web 前端 / 反向代理 | 后端 API 服务 | 8080 | HTTP/HTTPS | API 转发 |
| 后端 API 服务 | 数据库 / 事件存储（umadb） | 5432 | TCP | umadb 数据库与事件存储访问 |
| 后端 API 服务 | 对象/文件存储 | 9000 / 443 | S3/HTTPS | 文件/对象存储访问 |
| 后端 API 服务 | 中间件 / 调度 / 消息通道 | 待补充 | TCP/HTTP | 任务、消息、调度和重试 |
| Runtime Agent | 后端 API 服务 | 443 | HTTPS | 运行时控制与状态上报 |
| 后端 API 服务 | 安全聚合提供程序（Secure Aggregation Provider） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |
| 后端 API 服务 | 参与者轮次运行时（Participant Round Runtime） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |
| 后端 API 服务 | 聚合节点运行时（Aggregation Node Runtime） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |
| 后端 API 服务 | 轮次运行时引擎（Round Runtime Engine） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |
| 后端 API 服务 | 轮次运行时引擎观察（Round Runtime Engine Observation） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |
| 后端 API 服务 | 已重试轮次运行时引擎（Retried Round Runtime Engine） | 待补充 | HTTPS/TCP | 执行连通性、认证和契约检查 |

- 对外开放 Web 入口前，确认 DNS 名称和 TLS 证书。
- 确认是否需要公网出站、HTTP 代理或私有镜像仓库访问。
- 按连接方向确认防火墙规则，尤其是 Runtime Agent 的主动连接方向。
- 所有节点启用 NTP/时间同步。

## 五、安装前准备/FLP-DOC-PIP

### 5.1 安装介质确认/FLP-DOC-SECTION-2

安装前确认交付包、镜像标签、配置模板、脚本、许可证文件和 SHA256 校验值。

```text
联邦学习平台-federation-learning-platform-V0.1.0/
|-- docker-compose.yml
|-- .env.example
|-- config/
|-- scripts/
|   |-- install.sh
|   |-- start.sh
|   |-- stop.sh
|   |-- backup.sh
|   `-- migrate.sh
|-- images/
|-- LICENSE
`-- README.md
```

| 介质 | 版本 | 校验值 | 说明 |
| --- | --- | --- | --- |
| 联邦学习平台-federation-learning-platform-backend | V0.1.0 | SHA256:<...> | 后端服务安装包或容器镜像。 |
| 联邦学习平台-federation-learning-platform-web | V0.1.0 | SHA256:<...> | Web 前端安装包或容器镜像。 |
| 联邦学习平台-federation-learning-platform-runtime-agent | V0.1.0 | SHA256:<...> | Runtime Agent 安装包或容器镜像。 |
| docker-compose.yml / k8s manifests | V0.1.0 | SHA256:<...> | Docker Compose 或 Kubernetes 部署描述文件。 |
| .env.example / config/ | V0.1.0 | SHA256:<...> | 启动前需要复制并填写的配置模板。 |
| scripts/ | V0.1.0 | SHA256:<...> | 安装、启停、备份、迁移和诊断脚本。 |
| LICENSE / license.key | V0.1.0 | SHA256:<...> | 已安装产品使用的许可证或授权文件。 |

### 5.2 准备项检查/FLP-DOC-SECTION-3

| 准备项 | 命令 / 操作 | 期望结果 |
| --- | --- | --- |
| 操作系统就绪 | `uname -a` / `hostnamectl` | 主机名、OS 版本、架构和内核已确认。 |
| 时间同步就绪 | `timedatectl status` | NTP 已启用，系统时间已同步。 |
| 容器运行时就绪 | `docker --version` / `docker compose version` | Docker/Podman 和 compose 插件返回受支持版本。 |
| 安装目录就绪 | `mkdir -p /opt/<product> /var/log/<product>` | 安装、配置、日志、数据和备份目录存在且权限正确。 |
| 安装用户就绪 | `id <install_user>` | 安装用户存在，并具备必要 sudo 或服务操作权限。 |
| 数据库就绪 | `psql -h <db_host> -U <user> -d umadb` | 迁移账号或应用账号可成功连接 umadb。 |
| 网络就绪 | `nc -vz <host> <port>` | 可从正确来源节点访问必要端口。 |
| 存储就绪 | `aws s3 ls s3://<bucket>` | 应用凭据可列出或写入存储桶/目录。 |
| 证书就绪 | `openssl x509 -in <cert.pem> -noout -dates` | 证书存在、未过期，并与目标域名匹配。 |

## 六、安装步骤/FLP-DOC-IS

| 步骤 | 操作目的 | 命令 | 预期输出 | 异常处理 |
| --- | --- | --- | --- | --- |
| 安装基础环境 | 验证 OS、目录、用户、运行时和安装包完整性。 | `./scripts/check-env.sh` | 环境检查通过，无阻断错误。 | 先修复运行时、权限、目录或校验值问题，再继续安装。 |
| 初始化 umadb 与事件存储结构 | 创建或迁移应用表、事件存储表和读侧 schema。 | `./scripts/migrate.sh` | 迁移完成，并记录当前 schema 与事件存储版本。 | 检查数据库连通性、权限、迁移日志和回滚计划。 |
| 部署中间件 | 启动消息、缓存、调度或集成运行时服务。 | `docker compose up -d redis mq` | 中间件容器或服务运行并可访问。 | 检查中间件日志、端口、凭据和卷权限。 |
| 部署后端 API | 启动 API 服务，并连接数据库、存储和依赖项。 | `docker compose up -d backend` | 后端服务运行，健康检查可访问。 | 检查应用日志、配置值、数据库连接和依赖可达性。 |
| 部署前端 | 启动 Web 前端或反向代理入口。 | `docker compose up -d web` | Web 入口可通过配置的 HTTP/HTTPS 地址访问。 | 检查反向代理配置、TLS 证书、静态资源和 API 上游。 |
| 部署 Runtime Agent | 启动运行侧 Agent 并连接平台。 | `docker compose up -d runtime-agent` | Agent 上报已启动或已连接状态。 | 检查 Agent Token、平台地址、DNS、防火墙和运行日志。 |
| 启动全部服务 | 按依赖顺序启动完整系统。 | `docker compose up -d` | 所有必要容器或服务处于运行状态。 | 执行状态和日志命令定位失败组件。 |

## 七、配置说明/FLP-DOC-CI

| 参数 | 必填 | 默认值 | 示例 | 说明 |
| --- | --- | --- | --- | --- |
| DB_HOST | 是 | - | 10.0.0.20 | 数据库主机或服务名。 |
| DB_PORT | 否 | 5432 | 5432 | 数据库监听端口。 |
| DB_NAME | 是 | umadb | umadb | 统一应用数据库名称，当前固定为 umadb。 |
| DB_USER | 是 | - | <db_user> | 应用数据库用户。 |
| DB_PASSWORD | 是 | - | <database_password> | 密钥值；存入密钥管理工具，不得提交真实值。 |
| SERVER_PORT | 否 | 8080 | 8080 | 后端 API 监听端口。 |
| PUBLIC_BASE_URL | 是 | - | https://example.com | 对外 Web 入口 URL。 |
| JWT_SECRET | 是 | - | <random_secret> | 密钥值；存入密钥管理工具，不得提交真实值。 |
| LOG_LEVEL | 否 | INFO | INFO | 应用日志级别。 |
| STORAGE_ENDPOINT | 是 | - | https://s3.example.com | 对象/文件存储端点。 |
| STORAGE_BUCKET | 是 | - | 联邦学习平台-federation-learning-platform-files | 对象/文件存储桶或命名空间。 |
| PLATFORM_API_URL | 是 | - | https://platform.example.com | Runtime Agent 使用的平台 API 地址。 |
| RUNTIME_AGENT_TOKEN | 是 | - | <agent_token> | 密钥值；存入密钥管理工具，不得提交真实值。 |

## 八、初始化/FLP-DOC-INIT

| 初始化项 | 操作 | 期望结果 |
| --- | --- | --- |
| umadb 初始化 | `./scripts/init-db.sh` | schema、事件存储表和迁移元数据已初始化。 |
| 管理员初始化 | 在站点的 IAM 服务启用 `MEDOL_SECURITY_ADMIN_BOOTSTRAP_ENABLED` 并配置 `MEDOL_SECURITY_ADMIN_BOOTSTRAP_SETUP_TOKEN`。直接访问 `<PUBLIC_BASE_URL>/setup/admin`，在表单中输入通过安全渠道单独收到的初始化口令。 | 使用本地认证时，管理员自行设置用户名和密码。初始化成功并验证登录后，关闭初始化开关并移除口令。 |
| 基础参数初始化 | `./scripts/init-config.sh` | 默认系统参数已写入并可查询。 |
| 基础/参考数据初始化 | Import 字典维护（Dictionary Maintenance） | 必要字典、参考数据或租户初始化值已导入。 |
| 许可证初始化 | Copy license file or configure license key | 许可证被接受，产品授权有效。 |

## 九、启动与停止/FLP-DOC-SS

| 操作 | 命令 | 说明 |
| --- | --- | --- |
| 启动 | `docker compose up -d` / `systemctl start <service>` | 按依赖顺序启动服务。 |
| 停止 | `docker compose down` / `systemctl stop <service>` | 除特殊要求外，先停止应用服务，再停止数据服务。 |
| 重启 | `docker compose restart` / `systemctl restart <service>` | 配置或版本变更后重启服务。 |
| 状态检查 | `docker compose ps` / `systemctl status <service>` | 检查进程/容器状态和健康状态。 |

- 推荐启动顺序：umadb 数据库 / 事件存储 -> 中间件 -> 后端 API -> Web 前端 -> Runtime Agent。
- 推荐停止顺序：Runtime Agent -> Web 前端 -> 后端 API -> 中间件 -> umadb 数据库 / 事件存储。

## 十、安装验证/FLP-DOC-IV

| 验证层级 | 验证方式 | 通过标准 |
| --- | --- | --- |
| 基础设施验证 | `docker compose ps` / service status | 所有必要服务处于运行或 healthy 状态。 |
| 应用健康检查 | `curl -fsS <base_url>/health` | 健康检查接口返回 UP/healthy 状态。 |
| 事件存储验证 | `psql -h <db_host> -U <user> -d umadb -c "select 1"` | umadb 可连接，并可作为应用事件存储使用。 |
| 页面访问验证 | Open `<PUBLIC_BASE_URL>` in browser | 浏览器可通过配置 URL 打开登录页或控制台。 |
| 管理员登录验证 | 使用初始化管理员账号登录。 | 登录成功，并可访问管理员控制台。 |
| 业务冒烟验证 | 执行代表性冒烟能力: 注册组织（Register Organization）, 使暂存文件过期（Expire Staged File）, 组织目录（Organization Directory） | 选定操作成功，且可检查相关查询或状态视图。 |

## 十一、升级与回滚/FLP-DOC-UR

| 阶段 | 操作 | 说明 |
| --- | --- | --- |
| 备份 | 备份 umadb、上传文件、配置和当前版本包。 | 未验证备份前不得开始升级。 |
| 停止服务 | 按文档顺序停止前端、后端、Worker 和 Agent。 | 避免消费者处理半成品部署。 |
| 升级程序 | 将程序包、镜像或部署描述文件替换为目标版本。 | 确认版本兼容性和发行说明。 |
| 迁移 | 执行 umadb 数据库和事件存储迁移或兼容性脚本。 | 确认迁移是自动执行还是手工执行。 |
| 验证 | 启动服务并执行安装验证。 | 冒烟检查通过前不得交付。 |
| 回滚 | 必要时恢复上一版本程序包、配置快照和 umadb 备份。 | 回滚前记录数据丢失风险和恢复点。 |

## 十二、故障排查/FLP-DOC-TS

### 12.1 日志位置/FLP-DOC-LL

| 组件 | 日志位置 | 检查命令 |
| --- | --- | --- |
| Web 前端 / 反向代理 | /var/log/nginx/ or container logs | `docker compose logs -f web` |
| 后端 API 服务 | /opt/<product>/logs/application.log | `docker compose logs -f backend` |
| 数据库 / 事件存储（umadb） | umadb 数据库服务日志 | `docker compose logs -f db` |
| Runtime Agent | /opt/<product-agent>/logs/ | `docker compose logs -f runtime-agent` |

### 12.2 常见问题/FLP-DOC-FAQ

| 问题 | 可能原因 | 检查方法 |
| --- | --- | --- |
| 页面打不开 | Web 前端、反向代理、DNS、TLS 或防火墙问题 | `docker compose ps web` / `systemctl status nginx` |
| 后端启动失败 | umadb 数据库或事件存储连接/配置失败 | 检查 DB_HOST、DB_PORT、DB_NAME=umadb、DB_USER、DB_PASSWORD |
| 登录失败 | 管理员或认证初始化未完成 | Check administrator initialization and authentication config |
| 外部依赖不可用 | 网络、DNS、凭据或白名单问题 | `nc -vz <host> <port>` and dependency logs |
| 文件上传失败 | 存储端点、桶、凭据、大小限制或清理策略问题 | Check storage endpoint, bucket, credential, and size limit |
