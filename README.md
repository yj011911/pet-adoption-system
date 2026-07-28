# 🐾 宠物管理系统（Pet Adoption System）

一个前后端分离的宠物领养管理平台，覆盖 **宠物管理、领养审批闭环、健康档案、实时通知、社区发现、全文搜索、短信/邮件** 等完整业务，
使用 Docker Compose 四容器编排，可在 **1G 内存的低配云服务器** 上完整运行。

> 后端 Spring Boot 3 · 前端 Vue 3 · 数据库 MySQL 8 · 缓存 Redis · 部署 Docker + Nginx

---

## ✨ 功能特性

### 用户端
- 🐕 宠物浏览 / 详情 / 收藏 / 留言评论
- 🔍 中文全文搜索（MySQL ngram 全文索引，告别 `LIKE '%%'` 全表扫描）
- 📝 在线申请领养，实时跟踪审批进度
- 🏥 「我的宠物」专属视角：已领养列表 + 健康档案 + 疫苗到期提醒
- 📅 看宠预约
- 🌐 《发现》社区：发帖、图片分享
- 🔔 通知中心：留言 / 公告 / 收藏动态 / 审批结果，WebSocket 实时推送 + 落库持久化 + 点击直达
- 🔐 个人安全中心：改密码（全设备强制下线）、换绑手机、登录记录查询

### 管理端
- 📋 宠物 / 品种 / 用户 / 公告管理
- ✅ 领养申请审批（申请 / 通过 / 拒绝的状态机流转，数据库层防并发超领）
- 📊 数据统计大屏
- 💉 健康档案管理：体检记录、疫苗接种、医疗记录

---

## 🏗️ 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 3 · Spring Security · MyBatis-Plus · JWT（双 Token）|
| 数据库 | MySQL 8（ngram 全文索引 / utf8mb4）|
| 缓存 | Redis（缓存 / 验证码 / 限流 / JWT 黑名单 / 强制下线）|
| 实时通信 | WebSocket（STOMP + SockJS）|
| 前端 | Vue 3（组合式 API）· Pinia · Vue Router · Vite · Axios |
| 第三方服务 | 阿里云短信 · SMTP 邮件 |
| 部署 | Docker Compose（MySQL + Redis + 后端 + Nginx 四容器）|

### 设计亮点

- **双 Token 认证**：AccessToken(30min) + RefreshToken(7天) 轮转，前端 401 无感刷新（含并发防抖）；Redis 黑名单（TTL=令牌剩余有效期）+ 改密时间戳，解决 JWT 无法主动失效的问题
- **并发正确性**：领养采用单条 `UPDATE ... WHERE status='available'` 状态机 CAS 防超领；验证码防重发用 Redis `SET NX EX` 原子命令；登录限流用 `INCR + EXPIRE`，多实例天然正确
- **缓存设计**：Cache-Aside 模式（`@Cacheable`/`@CacheEvict`）、空值缓存防穿透、TTL 随机偏移防雪崩、48MB maxmemory + allkeys-lru
- **小内存生存**：JVM `-Xmx256m`、容器 mem_limit、swap 兜底，1G 服务器稳定运行四容器
- **安全**：BCrypt 密码存储、前端 SHA-256 预哈希（HTTP 环境自动降级）、敏感配置全部环境变量化、`#{}` 预编译防注入

---

## 🚀 快速开始

### 方式一：Docker Compose 一键启动（推荐）

前置要求：Docker / Docker Compose

```bash
# 1. 克隆项目
git clone https://github.com/yj011911/pet-adoption-system.git
cd pet-adoption-system

# 2. 配置环境变量（必须！缺少 JWT_SECRET / REDIS_PASSWORD 会拒绝启动）
cp .env.example .env
# 编辑 .env，填入自己的密钥（JWT_SECRET 需 ≥48 字节随机字符串）

# 3. 启动
docker compose up -d --build

# 4. 访问
# 前端：http://localhost
# API 文档（开发环境）：http://localhost:8080/swagger-ui.html
```

### 方式二：本地开发

前置要求：JDK 17+ · Maven · Node.js 18+ · MySQL 8 · Redis

```bash
# 1. 初始化数据库（utf8mb4）
mysql -u root -p -e "CREATE DATABASE pet_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p pet_db < deploy/schema.sql

# 2. 配置环境变量（参考 .env.example，或直接改 application.properties 的本地默认值）
cp .env.example .env

# 3. 启动后端
mvn spring-boot:run

# 4. 启动前端（另开终端）
cd frontend
npm install
npm run dev
# 浏览器访问 http://localhost:5173（Vite 已配置 /api 代理）
```

### 默认账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | 123456 |
| 普通用户 | user1 | 123456 |

> ⚠️ **部署到公网后第一件事**：登录后立即在「安全中心」修改默认密码。

---

## 📁 项目结构

```
.
├── src/main/java/com/example/
│   ├── config/          # Security / Redis / WebSocket / MyBatis-Plus 配置
│   ├── controller/      # REST 接口
│   ├── service/         # 业务层（接口 + Impl）
│   ├── mapper/          # MyBatis-Plus Mapper
│   ├── model/           # 实体与 DTO
│   ├── security/        # JWT 过滤器 / 工具 / 密码校验
│   ├── scheduler/       # 健康提醒定时任务
│   └── GlobalExceptionHandler.java
├── src/test/            # 单元测试 + 集成测试
├── frontend/            # Vue 3 前端
│   └── src/
│       ├── api/         # axios 封装（401 无感刷新）
│       ├── stores/      # Pinia
│       ├── services/    # WebSocket 客户端
│       └── views/       # 页面
├── deploy/              # 部署资产
│   ├── DEPLOY.md        # 1G 服务器完整部署手册（含踩坑记录）
│   ├── schema.sql       # 全量建库脚本
│   ├── migrate-1.0-to-2.0.sql  # 幂等迁移脚本
│   └── nginx.conf       # Nginx 配置（WebSocket 升级头 / SPA 回退）
├── docker-compose.yml   # 四容器编排
├── backend.Dockerfile
├── frontend.Dockerfile
└── .env.example         # 环境变量模板
```

---

## ⚙️ 环境变量说明

所有敏感配置通过环境变量注入（详见 [.env.example](.env.example)）：

| 变量 | 说明 | 必填 |
|------|------|------|
| `JWT_SECRET` | JWT 签名密钥（≥48 字节随机串） | ✅ Docker 启动强校验 |
| `REDIS_PASSWORD` | Redis 密码 | ✅ Docker 启动强校验 |
| `MYSQL_ROOT_PASSWORD` / `MYSQL_APP_PASSWORD` | 数据库密码 | ✅ |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | SMTP 邮箱与授权码 | 可选（不配则邮件功能停用）|
| `ALIYUN_SMS_ACCESS_KEY_ID` / `..._SECRET` | 阿里云短信凭证 | 可选（不配则短信功能停用）|

---

## 📦 生产部署

完整的低配服务器（1G 内存）部署流程见 [deploy/DEPLOY.md](deploy/DEPLOY.md)，包括：

- Swap 分区配置（1G 服务器必做）
- JVM / 容器内存参数调优
- Nginx 反向代理（WebSocket 升级头、SPA history 路由回退）
- 1.0 → 2.0 数据库幂等迁移
- 防火墙与安全组设置

---

## 🧪 测试

```bash
mvn test
```

包含 Controller 层测试、Service 层测试、JWT / 密码校验单元测试与系统集成测试（测试环境使用独立的 H2/嵌入式配置，不依赖真实 Redis）。

---

## 📄 License

本项目仅供学习交流使用。
