# 🚀 启动指南

## 环境要求

| 软件 | 版本 | 当前状态 |
|------|------|----------|
| **Java** | 21+ | ❌ 当前为 1.8.0_181 |
| **Maven** | 3.8+ | 待检查 |
| **Docker** | 20+ | 待检查 |
| **Docker Compose** | 2.0+ | ❌ 未安装 |

---

## 方式一：使用 Maven（推荐）

### 1. 安装 Java 21

```bash
# macOS (使用 Homebrew)
brew install openjdk@21

# 或者下载 Oracle JDK
# https://www.oracle.com/java/technologies/downloads/#java21
```

### 2. 设置 JAVA_HOME

```bash
# 添加到 ~/.zshrc 或 ~/.bashrc
export JAVA_HOME=/usr/local/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
```

### 3. 启动应用

```bash
cd backend
mvn spring-boot:run
```

### 4. 验证

```bash
curl http://localhost:8080/actuator/health
# 返回：{"status":"UP"}
```

---

## 方式二：使用 Docker（最简单）

### 1. 安装 Docker Desktop

- macOS: https://docs.docker.com/desktop/install/mac-install/
- Windows: https://docs.docker.com/desktop/install/windows-install/

### 2. 启动基础设施

```bash
cd backend
docker-compose -f docker-compose.dev.yml up -d
```

### 3. 启动应用

```bash
# 方式 A: 直接在容器中运行
docker-compose up

# 方式 B: 本地运行 Maven
mvn spring-boot:run
```

---

## 方式三：IDE 启动

### IntelliJ IDEA

1. 打开项目：`File → Open → backend/pom.xml`
2. 等待 Maven 导入完成
3. 运行 `AnalysisPlatformApplication.java`
4. 访问：http://localhost:8080

### Eclipse

1. `File → Import → Maven → Existing Maven Projects`
2. 选择 `backend` 目录
3. 运行 `AnalysisPlatformApplication.java`

---

## 启动后的 API 测试

### 1. 健康检查

```bash
curl http://localhost:8080/actuator/health
```

### 2. 创建项目

```bash
curl -X POST "http://localhost:8080/api/projects" \
  -H "Content-Type: multipart/form-data" \
  -F "name=测试项目" \
  -F "sourceType=GIT" \
  -F "gitUrl=https://github.com/example/repo.git"
```

### 3. 获取项目列表

```bash
curl http://localhost:8080/api/projects
```

---

## 常见问题

### 问题 1: Java 版本不兼容

**错误**: `Unsupported class file major version 65`

**解决**: 升级到 Java 21

```bash
java -version  # 检查版本
```

### 问题 2: 端口被占用

**错误**: `Port 8080 was already in use`

**解决**: 

```bash
# 查找占用端口的进程
lsof -i :8080

# 杀死进程
kill -9 <PID>

# 或修改端口
# 在 application.yml 中修改：server.port=8081
```

### 问题 3: Docker 启动失败

**解决**:

```bash
# 重启 Docker
# macOS
colima restart

# 或重启 Docker Desktop
```

---

## 当前状态

**项目已准备就绪**，但需要：

1. ✅ 代码已完整实现
2. ✅ 配置文件已就绪
3. ❌ 需要 Java 21 环境
4. ❌ 需要启动基础设施（PostgreSQL/Redis/MinIO）

---

## 下一步

### 立即可做

1. **安装 Java 21**
2. **安装 Docker Desktop**
3. **启动基础设施**
4. **运行应用**

### 验证清单

- [ ] Java 21 已安装
- [ ] Maven 已安装
- [ ] Docker 已安装
- [ ] 应用成功启动
- [ ] 健康检查通过
- [ ] 可以创建项目

---

## 联系支持

如有问题，请查看：
- 完整文档：`COMPLETION_REPORT.md`
- 设计文档：`docs/superpowers/specs/`
- 测试脚本：`scripts/run-all-tests.sh`
