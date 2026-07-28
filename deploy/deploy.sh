#!/bin/bash
# ============================================================
# 宠物管理系统 - 一键部署脚本
# 用法：
#   ./deploy.sh          # 全量部署（后端+前端+数据库）
#   ./deploy.sh backend  # 仅更新后端
#   ./deploy.sh frontend # 仅更新前端
# ============================================================

set -e

# ====== 配置 ======
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SERVER_USER="root"
SERVER_HOST="${DEPLOY_HOST:?请通过环境变量 DEPLOY_HOST 指定服务器IP，如：DEPLOY_HOST=1.2.3.4 ./deploy.sh}"
SERVER_DIR="/opt/pet-system"
ARCHIVE="/tmp/pet-deploy.tar.gz"

JAVA_HOME="${JAVA_HOME:-/path/to/your/jdk}"
MVN="${MVN:-mvn}"
NPM_CACHE="${NPM_CACHE:-$HOME/.npm-cache}"

MODE="${1:-all}"  # all / backend / frontend

echo "=========================================="
echo "  宠物管理系统 - 一键部署"
echo "  模式: $MODE"
echo "=========================================="

# ====== 1. 本地构建 ======
if [ "$MODE" = "all" ] || [ "$MODE" = "backend" ]; then
    echo ""
    echo "[1/4] 构建后端 JAR ..."
    export JAVA_HOME
    export PATH="$JAVA_HOME/bin:$PATH"
    "$MVN" clean package -DskipTests -B -f "$PROJECT_DIR/pom.xml" -q
    echo "  ✅ 后端构建完成"
fi

if [ "$MODE" = "all" ] || [ "$MODE" = "frontend" ]; then
    echo ""
    echo "[2/4] 构建前端 dist ..."
    cd "$PROJECT_DIR/frontend"
    npm run build --cache "$NPM_CACHE" 2>/dev/null || npm run build
    echo "  ✅ 前端构建完成"
fi

# ====== 2. 打包 ======
echo ""
echo "[3/4] 打包项目文件 ..."
cd "D:/IdeaFile"

if [ "$MODE" = "backend" ]; then
    # 只打包后端相关文件
    tar -czf "$ARCHIVE" \
        --exclude='node_modules' --exclude='.git' --exclude='.idea' \
        Study/target \
        Study/docker-compose.yml \
        Study/backend.Dockerfile \
        Study/deploy/schema.sql \
        Study/.dockerignore
    echo "  ✅ 后端包打包完成 ($(du -h "$ARCHIVE" | cut -f1))"
elif [ "$MODE" = "frontend" ]; then
    # 只打包前端相关文件
    tar -czf "$ARCHIVE" \
        --exclude='node_modules' --exclude='.git' --exclude='.idea' \
        Study/frontend/dist \
        Study/frontend.Dockerfile \
        Study/deploy/nginx.conf \
        Study/.dockerignore
    echo "  ✅ 前端包打包完成 ($(du -h "$ARCHIVE" | cut -f1))"
else
    # 全量打包
    tar -czf "$ARCHIVE" \
        --exclude='node_modules' --exclude='.git' --exclude='.idea' \
        --exclude='.DS_Store' --exclude='Thumbs.db' \
        Study/
    echo "  ✅ 全量包打包完成 ($(du -h "$ARCHIVE" | cut -f1))"
fi

# ====== 3. 上传 ======
echo ""
echo "[4/4] 上传到服务器 $SERVER_HOST ..."
echo "  （需要输入服务器密码）"
scp "$ARCHIVE" "$SERVER_USER@$SERVER_HOST:/root/pet-deploy.tar.gz"
echo "  ✅ 上传完成"

# ====== 4. 服务器部署 ======
echo ""
echo "=========================================="
echo "  上传完成！请在服务器终端执行以下命令："
echo "=========================================="
echo ""

if [ "$MODE" = "backend" ]; then
    echo "tar -xzf /root/pet-deploy.tar.gz -C $SERVER_DIR --strip-components=1"
    echo "cd $SERVER_DIR && docker compose up -d --build backend"
    echo "docker compose logs backend --tail=5"
elif [ "$MODE" = "frontend" ]; then
    echo "tar -xzf /root/pet-deploy.tar.gz -C $SERVER_DIR --strip-components=1"
    echo "cd $SERVER_DIR && docker compose up -d --build nginx"
    echo "docker compose ps"
else
    echo "cd $SERVER_DIR && docker compose down"
    echo "tar -xzf /root/pet-deploy.tar.gz -C $SERVER_DIR --strip-components=1"
    echo "docker compose up -d --build"
    echo "docker compose ps"
fi

echo ""
echo "访问地址: http://$SERVER_HOST"
echo "=========================================="

# 清理临时文件
rm -f "$ARCHIVE"
