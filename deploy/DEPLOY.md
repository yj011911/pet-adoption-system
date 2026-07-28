# 宠物管理系统 - Docker 部署指南

## 服务器配置要求

| 项目 | 最低配置 | 推荐配置 |
|------|---------|---------|
| CPU | 1 核 | 2 核 |
| 内存 | 1 GB（需加 swap） | 2 GB+ |
| 磁盘 | 20 GB | 40 GB+ |
| 系统 | Linux（CentOS/Ubuntu） | Ubuntu 22.04 |
| Docker | 20.10+ | 24.0+ |

## 第一步：服务器初始化

### 1.1 添加 Swap 分区（1G 内存服务器必须做）

SSH 连接到服务器后，执行以下命令：

```bash
# 创建 2GB swap 文件
dd if=/dev/zero of=/swapfile bs=1M count=2048

# 设置权限并启用
chmod 600 /swapfile
mkswap /swapfile
swapon /swapfile

# 设置开机自动启用
echo '/swapfile none swap sw 0 0' >> /etc/fstab

# 验证
free -h
# 应显示 Swap: 2.0G
```

### 1.2 确认 Docker 已安装

你的服务器镜像已预装 Docker，验证一下：

```bash
docker --version
docker compose version
```

如果没有 `docker compose`，安装：

```bash
apt update && apt install -y docker-compose-plugin
```

## 第二步：本地构建与上传

### 2.0 前置：准备 .env（必做）

服务器项目目录下必须有 `.env` 文件（参照仓库里的 `.env.example`），至少配置：

```bash
JWT_SECRET=<≥48字节随机字符串>
REDIS_PASSWORD=<强密码>
MYSQL_ROOT_PASSWORD=<强密码>
MYSQL_APP_USER=petuser
MYSQL_APP_PASSWORD=<强密码>
```

缺 `JWT_SECRET` 或 `REDIS_PASSWORD` 时 `docker compose up` 会直接报错拒绝启动（故意设计，防止带开发默认值上线）。

生成随机密钥：

```bash
openssl rand -base64 48
```

### 2.1 在本地电脑上，进入项目目录

```bash
cd D:\IdeaFile\Study
```

### 2.2 上传项目到服务器

方式一：SCP（推荐）

```bash
# 将项目关键文件打包
# 在项目根目录执行（排除不需要的文件）
tar czf pet-project.tar.gz \
  --exclude='target' \
  --exclude='node_modules' \
  --exclude='.idea' \
  --exclude='.git' \
  --exclude='frontend/dist' \
  docker-compose.yml \
  backend.Dockerfile \
  frontend.Dockerfile \
  .dockerignore \
  pom.xml \
  src/ \
  frontend/ \
  deploy/

# 上传到服务器
scp pet-project.tar.gz root@<你的服务器IP>:/root/
```

方式二：如果你不想每次都打包，可以用 Git：

```bash
# 服务器上安装 Git
apt install -y git

# 把项目推到 GitHub/Gitee，然后在服务器上 clone
cd /root && git clone <你的仓库地址> pet-project
```

### 2.3 SSH 到服务器解压并构建

```bash
ssh root@<你的服务器IP>

# 解压（如果用了 SCP 方式）
cd /root
tar xzf pet-project.tar.gz -C pet-project
cd pet-project

# 构建并启动所有服务（首次构建需要下载依赖，约 5-10 分钟）
docker compose up -d --build

# 查看运行状态
docker compose ps

# 查看日志
docker compose logs -f
```

## 第三步：验证部署

### 3.1 检查所有容器运行状态

```bash
docker compose ps
```

正常应显示四个容器都是 `Up` 状态：

```
NAME           STATUS
pet-mysql      Up (healthy)
pet-redis      Up (healthy)
pet-backend    Up
pet-nginx      Up
```

### 3.2 访问网站

打开浏览器访问：

```
http://<你的服务器IP>
```

### 3.3 测试登录

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | 123456 |
| 普通用户 | user1 | 123456 |

> ⚠️ 上线后第一件事：用 admin 登录后立即在「安全中心」修改默认密码。

## 从 1.0 升级到 2.0（老库必做）

服务器上已有 1.0 数据库时，MySQL 容器不会重跑 `schema.sql`（数据在 volume 里持久化），
必须手动执行一次升级脚本，否则新功能（社区/通知/预约/全文搜索等）会因缺表报错：

```bash
# 在服务器项目目录执行（脚本幂等，重复执行不报错、不动已有数据）
docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pet_db < deploy/migrate-1.0-to-2.0.sql

# 抽查升级结果：应能看到 posts / notifications / appointments 等新表
docker compose exec mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pet_db -e "SHOW TABLES;"
```

> 升级前建议先备份：`docker compose exec mysql mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" pet_db > backup-$(date +%F).sql`

## 第四步：防火墙设置

阿里云轻量服务器需要在控制台开放端口：

1. 进入阿里云控制台 → 轻量应用服务器 → 你的实例
2. 点击「防火墙」标签
3. 添加规则：

| 协议 | 端口 | 说明 |
|------|------|------|
| TCP | 80 | HTTP 访问 |
| TCP | 443 | HTTPS 访问（后续配 SSL 时用） |

## 常用运维命令

```bash
# 查看所有容器状态
docker compose ps

# 查看后端日志
docker compose logs -f backend

# 重启后端（不重建镜像）
docker compose restart backend

# 停止所有服务
docker compose down

# 重新构建并启动（代码更新后）
docker compose up -d --build

# 清理旧镜像（释放磁盘空间）
docker image prune -f

# 查看磁盘使用
docker system df
```

## 更新部署（代码修改后）

```bash
# 1. 在本地重新打包上传
tar czf pet-project.tar.gz --exclude='target' --exclude='node_modules' \
  --exclude='.idea' --exclude='.git' --exclude='frontend/dist' \
  docker-compose.yml backend.Dockerfile frontend.Dockerfile \
  .dockerignore pom.xml src/ frontend/ deploy/

scp pet-project.tar.gz root@<你的服务器IP>:/root/

# 2. SSH 到服务器
ssh root@<你的服务器IP>
cd /root/pet-project

# 3. 解压覆盖 + 重建
tar xzf ../pet-project.tar.gz
docker compose up -d --build

# 数据库数据不会丢失（存在 Docker volume 中）
```

## 绑定域名（可选）

如果你购买了域名：

1. 域名解析：添加 A 记录，指向 `<你的服务器IP>`
2. 等 DNS 生效（几分钟到几小时）
3. 在服务器上用 certbot 申请免费 SSL 证书：

```bash
apt install -y certbot
docker compose exec nginx certbot --nginx -d yourdomain.com
```

## 故障排查

```bash
# 后端启动失败 → 查看日志
docker compose logs backend

# MySQL 连接失败 → 检查容器是否就绪
docker compose logs mysql

# Nginx 502 → 后端可能还没启动完成，等 30 秒再试
docker compose restart nginx

# 磁盘满了 → 清理
docker system prune -a
```
