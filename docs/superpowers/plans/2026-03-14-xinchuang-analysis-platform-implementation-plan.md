# 信创改造分析平台 - 实现计划

> **For agentic workers:** Use subagent-driven-development or executing-plans.

**Goal:** 构建一个完整的信创改造分析平台 MVP，支持依赖分析、代码扫描、SQL 解析和存储过程转换（基于 ANTLR4）

**Architecture:** 单体架构 + 模块化设计，FastAPI 后端 + Vue3 前端，PostgreSQL 存储元数据，MinIO 文件存储，Celery 异步任务

**Tech Stack:** FastAPI, Python 3.11, Vue3, TypeScript, PostgreSQL, MinIO, Redis, Celery, ANTLR4

---

## 审查意见采纳说明

基于 spec-document-reviewer 的审查意见，实现时注意：

| 问题 | 采纳方案 |
|------|----------|
| **javalang 库限制** | MVP 阶段聚焦 Java 8 基础语法，复杂语法标记限制 |
| **W3-W4 时间紧张** | 实际执行时 W3-W4 合并为 2 周弹性周期 |
| **多数据库范围** | MVP 优先支持达梦数据库，其他数据库 Phase 2 |
| **Celery 复杂度** | MVP 使用简单异步（asyncio），Celery 留作 Phase 2 优化 |
| **测试覆盖率** | 核心模块（规则引擎、SQL 解析）70%，整体 50% |

---

## Phase 1: 项目框架 + 认证安全 (W1-2)

### Task 1.1: 项目初始化

**Files:**
- Create: `backend/pyproject.toml`
- Create: `backend/app/__init__.py`
- Create: `backend/app/main.py`
- Create: `backend/app/config.py`
- Create: `.gitignore`
- Create: `docker-compose.dev.yml`

```toml
# backend/pyproject.toml
[project]
name = "xinchuang-analysis"
version = "0.1.0"
requires-python = ">=3.11"
dependencies = [
    "fastapi>=0.109.0",
    "uvicorn[standard]>=0.27.0",
    "sqlalchemy>=2.0.0",
    "asyncpg>=0.29.0",
    "psycopg2-binary>=2.9.9",
    "pydantic>=2.5.0",
    "pydantic-settings>=2.1.0",
    "python-jose[cryptography]>=3.3.0",
    "passlib[bcrypt]>=1.7.4",
    "python-multipart>=0.0.6",
    "minio>=7.2.0",
    "redis>=5.0.0",
]

[project.optional-dependencies]
dev = [
    "pytest>=7.4.0",
    "pytest-cov>=4.1.0",
    "pytest-asyncio>=0.23.0",
    "httpx>=0.26.0",
]

[tool.pytest.ini_options]
asyncio_mode = "auto"
testpaths = ["tests"]
```

```python
# backend/app/main.py
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .config import settings

app = FastAPI(
    title="信创改造分析平台",
    description="银行系统信创改造分析工具",
    version="0.1.0"
)

# CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.ALLOWED_ORIGINS,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health")
async def health_check():
    return {"status": "ok", "version": "0.1.0"}
```

```python
# backend/app/config.py
from pydantic_settings import BaseSettings
from functools import lru_cache

class Settings(BaseSettings):
    # App
    APP_NAME: str = "信创改造分析平台"
    DEBUG: bool = True
    
    # Database
    DATABASE_URL: str = "postgresql://postgres:devpass@localhost:5432/xinchuang"
    
    # Redis
    REDIS_URL: str = "redis://localhost:6379/0"
    
    # MinIO
    MINIO_ENDPOINT: str = "localhost:9000"
    MINIO_ACCESS_KEY: str = "minioadmin"
    MINIO_SECRET_KEY: str = "minioadmin"
    MINIO_BUCKET: str = "projects"
    
    # JWT
    SECRET_KEY: str = "your-secret-key-change-in-production"
    ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 30
    
    # Security
    ALLOWED_ORIGINS: list[str] = ["http://localhost:5173"]
    
    class Config:
        env_file = ".env"

@lru_cache()
def get_settings() -> Settings:
    return Settings()

settings = get_settings()
```

```yaml
# docker-compose.dev.yml
version: '3.8'

services:
  postgres:
    image: postgres:15
    ports:
      - "5432:5432"
    environment:
      POSTGRES_DB: xinchuang
      POSTGRES_PASSWORD: devpass
    volumes:
      - postgres_data:/var/lib/postgresql/data

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  minio:
    image: minio/minio
    ports:
      - "9000:9000"
      - "9001:9001"
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    volumes:
      - minio_data:/data
    command: server /data --console-address ":9001"

volumes:
  postgres_data:
  minio_data:
```

```bash
# .gitignore
__pycache__/
*.py[cod]
*$py.class
*.so
.env
.venv/
venv/
IDEA/
.vscode/
*.log
.pytest_cache/
.coverage
htmlcov/
dist/
build/
*.egg-info/
uploads/
```

- [ ] **Step 1: 创建项目目录结构**
- [ ] **Step 2: 创建上述文件**
- [ ] **Step 3: 运行 `docker-compose -f docker-compose.dev.yml up -d`**
- [ ] **Step 4: 验证 `curl http://localhost:8000/health` 返回 OK**
- [ ] **Step 5: 提交 `git commit -m "feat: 项目初始化 - FastAPI 框架搭建"`**

---

### Task 1.2: 数据库模型

**Files:**
- Create: `backend/app/db/base.py`
- Create: `backend/app/db/session.py`
- Create: `backend/app/models/user.py`
- Create: `backend/app/models/project.py`
- Create: `backend/app/models/task.py`
- Create: `backend/app/models/rule.py`
- Create: `backend/app/models/audit.py`
- Create: `backend/app/db/migrations/001_initial.sql`

```python
# backend/app/db/base.py
from sqlalchemy.orm import declarative_base

Base = declarative_base()
```

```python
# backend/app/db/session.py
from sqlalchemy.ext.asyncio import create_async_engine, AsyncSession
from sqlalchemy.orm import sessionmaker

from app.config import settings
from .base import Base

engine = create_async_engine(settings.DATABASE_URL, echo=True)
async_session = sessionmaker(engine, class_=AsyncSession, expire_on_commit=False)

async def init_db():
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
```

```python
# backend/app/models/user.py
from sqlalchemy import Column, String, Boolean, TIMESTAMP
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.sql import func
import uuid

from app.db.base import Base

class User(Base):
    __tablename__ = "users"
    
    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    username = Column(String(100), unique=True, nullable=False, index=True)
    email = Column(String(255), unique=True, nullable=False, index=True)
    password_hash = Column(String(255), nullable=False)
    role = Column(String(20), default="ANALYST")  # ADMIN/ANALYST/VIEWER
    department = Column(String(100))
    is_active = Column(Boolean, default=True)
    created_at = Column(TIMESTAMP(timezone=True), server_default=func.now())
    updated_at = Column(TIMESTAMP(timezone=True), onupdate=func.now())
```

```python
# backend/app/models/project.py
from sqlalchemy import Column, String, TEXT, TIMESTAMP, ForeignKey
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.sql import func
import uuid

from app.db.base import Base

class Project(Base):
    __tablename__ = "projects"
    
    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    name = Column(String(255), nullable=False)
    description = Column(TEXT)
    git_url = Column(String(500))
    upload_path = Column(String(500))
    source_type = Column(String(50))  # GIT/JAR/SOURCE
    status = Column(String(50), default="CREATED")
    target_database = Column(String(50))  # DAMENG/KINGBASE/OCEANBASE
    target_os = Column(String(50))  # KYLIN/UOS
    target_chip = Column(String(50))  # KUNPENG/HYGON
    created_by = Column(UUID(as_uuid=True), ForeignKey("users.id"))
    updated_by = Column(UUID(as_uuid=True), ForeignKey("users.id"))
    created_at = Column(TIMESTAMP(timezone=True), server_default=func.now())
    updated_at = Column(TIMESTAMP(timezone=True), onupdate=func.now())
```

```sql
-- backend/app/db/migrations/001_initial.sql
-- 初始数据库迁移脚本
-- 包含所有基础表：users, projects, analysis_tasks, transformation_rules, analysis_results, reports, audit_logs

-- (完整 SQL 见设计文档 Section 5)
```

- [ ] **Step 1: 创建数据库模型文件**
- [ ] **Step 2: 运行 `pytest tests/test_models.py` 验证模型**
- [ ] **Step 3: 运行迁移 `python -m app.db.migrate`**
- [ ] **Step 4: 验证表创建成功 `psql -d xinchuang -c "\dt"`**
- [ ] **Step 5: 提交 `git commit -m "feat: 数据库模型创建"`**

---

### Task 1.3: JWT 认证系统

**Files:**
- Create: `backend/app/security/jwt.py`
- Create: `backend/app/security/password.py`
- Create: `backend/app/api/deps.py`
- Create: `backend/app/api/v1/auth.py`
- Create: `backend/app/schemas/token.py`
- Create: `backend/app/schemas/user.py`

```python
# backend/app/security/jwt.py
from datetime import datetime, timedelta
from typing import Optional
from jose import jwt

from app.config import settings

def create_access_token(data: dict, expires_delta: Optional[timedelta] = None) -> str:
    to_encode = data.copy()
    expire = datetime.utcnow() + (expires_delta or timedelta(minutes=15))
    to_encode.update({"exp": expire})
    return jwt.encode(to_encode, settings.SECRET_KEY, algorithm=settings.ALGORITHM)

def decode_access_token(token: str) -> Optional[dict]:
    try:
        payload = jwt.decode(token, settings.SECRET_KEY, algorithms=[settings.ALGORITHM])
        return payload
    except Exception:
        return None
```

```python
# backend/app/security/password.py
from passlib.context import CryptContext

pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")

def hash_password(password: str) -> str:
    return pwd_context.hash(password)

def verify_password(plain_password: str, hashed_password: str) -> bool:
    return pwd_context.verify(plain_password, hashed_password)
```

```python
# backend/app/api/deps.py
from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from sqlalchemy.ext.asyncio import AsyncSession
from jose import JWTError

from app.db.session import async_session
from app.security.jwt import decode_access_token
from app.models.user import User

oauth2_scheme = OAuth2PasswordBearer(tokenUrl="api/v1/auth/login")

async def get_db() -> AsyncSession:
    async with async_session() as session:
        yield session

async def get_current_user(
    token: str = Depends(oauth2_scheme),
    db: AsyncSession = Depends(get_db)
) -> User:
    credentials_exception = HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="无法验证认证信息",
        headers={"WWW-Authenticate": "Bearer"},
    )
    payload = decode_access_token(token)
    if payload is None:
        raise credentials_exception
    user_id: str = payload.get("sub")
    if user_id is None:
        raise credentials_exception
    user = await db.get(User, user_id)
    if user is None or not user.is_active:
        raise credentials_exception
    return user
```

```python
# backend/app/api/v1/auth.py
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.ext.asyncio import AsyncSession
from datetime import timedelta

from app.db.session import async_session
from app.security.password import verify_password
from app.security.jwt import create_access_token
from app.config import settings
from app.schemas.token import Token
from app.schemas.user import UserLogin

router = APIRouter()

@router.post("/login", response_model=Token)
async def login(user_data: UserLogin, db: AsyncSession = Depends(async_session)):
    # TODO: 实现用户查询
    # user = await db.get(User, user_data.username)
    # if not user or not verify_password(user_data.password, user.password_hash):
    #     raise HTTPException(status_code=400, detail="用户名或密码错误")
    access_token = create_access_token(
        data={"sub": "user-id"},
        expires_delta=timedelta(minutes=settings.ACCESS_TOKEN_EXPIRE_MINUTES)
    )
    return {"access_token": access_token, "token_type": "bearer"}
```

- [ ] **Step 1: 创建 JWT 认证模块**
- [ ] **Step 2: 编写测试 `tests/test_auth.py`**
- [ ] **Step 3: 运行测试 `pytest tests/test_auth.py -v`**
- [ ] **Step 4: 使用 `httpx` 验证登录 API**
- [ ] **Step 5: 提交 `git commit -m "feat: JWT 认证系统实现"`**

---

### Task 1.4: 审计日志系统

**Files:**
- Create: `backend/app/services/audit.py`
- Create: `backend/app/models/audit.py`
- Create: `backend/app/middleware/audit.py`

```python
# backend/app/services/audit.py
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.audit import AuditLog
import uuid

class AuditService:
    async def log(
        self,
        db: AsyncSession,
        user_id: uuid.UUID,
        action: str,
        resource_type: str,
        resource_id: uuid.UUID = None,
        status: str = "SUCCESS",
        details: dict = None,
        request_ip: str = None,
        user_agent: str = None,
    ):
        log = AuditLog(
            user_id=user_id,
            action=action,
            resource_type=resource_type,
            resource_id=resource_id,
            status=status,
            details=details or {},
            request_ip=request_ip,
            user_agent=user_agent,
        )
        db.add(log)
        await db.commit()

audit_service = AuditService()
```

- [ ] **Step 1: 创建审计服务**
- [ ] **Step 2: 在关键 API 调用审计服务**
- [ ] **Step 3: 验证审计日志记录到数据库**
- [ ] **Step 4: 提交 `git commit -m "feat: 审计日志系统"`**

---

## Phase 2: 项目管理模块 (W3-4)

### Task 2.1: 文件上传服务 (MinIO)

**Files:**
- Create: `backend/app/services/storage.py`
- Create: `backend/app/api/v1/projects.py`
- Create: `backend/app/schemas/project.py`

```python
# backend/app/services/storage.py
from minio import Minio
from minio.error import S3Error
from app.config import settings
import io

class MinIOService:
    def __init__(self):
        self.client = Minio(
            settings.MINIO_ENDPOINT,
            access_key=settings.MINIO_ACCESS_KEY,
            secret_key=settings.MINIO_SECRET_KEY,
            secure=False
        )
    
    def upload_file(self, object_name: str, file_data: bytes, content_type: str = "application/octet-stream"):
        try:
            self.client.put_object(
                settings.MINIO_BUCKET,
                object_name,
                io.BytesIO(file_data),
                len(file_data),
                content_type=content_type,
            )
            return f"{settings.MINIO_BUCKET}/{object_name}"
        except S3Error as e:
            raise e
    
    def download_file(self, object_name: str) -> bytes:
        return self.client.get_object(settings.MINIO_BUCKET, object_name).data

storage_service = MinIOService()
```

- [ ] **Step 1: 创建 MinIO 服务**
- [ ] **Step 2: 创建 Bucket（如果不存在）**
- [ ] **Step 3: 编写上传/下载测试**
- [ ] **Step 4: 提交 `git commit -m "feat: MinIO 文件存储服务"`**

---

### Task 2.2: Git 仓库克隆

**Files:**
- Create: `backend/app/services/git.py`
- Modify: `backend/app/api/v1/projects.py`

```python
# backend/app/services/git.py
import subprocess
import tempfile
import shutil
from pathlib import Path

class GitService:
    async def clone(self, git_url: str, target_dir: Path) -> Path:
        """克隆 Git 仓库到本地"""
        if target_dir.exists():
            shutil.rmtree(target_dir)
        target_dir.mkdir(parents=True)
        
        try:
            subprocess.run(
                ["git", "clone", git_url, str(target_dir)],
                check=True,
                capture_output=True,
                timeout=300,  # 5 分钟超时
            )
            return target_dir
        except subprocess.CalledProcessError as e:
            raise Exception(f"Git 克隆失败：{e.stderr.decode()}")
        except subprocess.TimeoutExpired:
            raise Exception("Git 克隆超时（>5 分钟）")

git_service = GitService()
```

- [ ] **Step 1: 实现 Git 克隆服务**
- [ ] **Step 2: 编写测试（使用公共仓库测试）**
- [ ] **Step 3: 验证文件完整性**
- [ ] **Step 4: 提交 `git commit -m "feat: Git 仓库克隆服务"`**

---

### Task 2.3: 项目 CRUD API

**Files:**
- Modify: `backend/app/api/v1/projects.py`
- Create: `backend/app/api/v1/__init__.py`

```python
# backend/app/api/v1/projects.py
from fastapi import APIRouter, Depends, HTTPException, UploadFile, File, Form
from sqlalchemy.ext.asyncio import AsyncSession
from typing import List

from app.db.session import async_session
from app.models.project import Project
from app.schemas.project import ProjectCreate, ProjectResponse
from app.services.storage import storage_service
from app.services.git import git_service
import uuid

router = APIRouter()

@router.post("/", response_model=ProjectResponse)
async def create_project(
    name: str = Form(...),
    description: str = Form(None),
    git_url: str = Form(None),
    file: UploadFile = File(None),
    source_type: str = Form(...),  # GIT/JAR/SOURCE
    db: AsyncSession = Depends(async_session),
):
    # 验证输入
    if source_type == "GIT" and not git_url:
        raise HTTPException(400, "Git URL 不能为空")
    if source_type in ["JAR", "SOURCE"] and not file:
        raise HTTPException(400, "必须上传文件")
    
    # 创建项目记录
    project = Project(
        name=name,
        description=description,
        git_url=git_url,
        source_type=source_type,
        status="CREATED",
    )
    db.add(project)
    await db.commit()
    await db.refresh(project)
    
    # TODO: 异步处理文件下载/克隆
    
    return project

@router.get("/", response_model=List[ProjectResponse])
async def list_projects(
    page: int = 1,
    size: int = 20,
    status: str = None,
    db: AsyncSession = Depends(async_session),
):
    # TODO: 实现分页查询
    pass
```

- [ ] **Step 1: 实现项目 CRUD API**
- [ ] **Step 2: 编写集成测试**
- [ ] **Step 3: 使用 `httpx` 验证 API**
- [ ] **Step 4: 提交 `git commit -m "feat: 项目管理 CRUD API"`**

---

## Phase 3: 依赖分析引擎 (W4)

### Task 3.1: Maven POM 解析

**Files:**
- Create: `backend/app/analyzers/dependency/maven_parser.py`
- Create: `backend/app/analyzers/dependency/__init__.py`

```python
# backend/app/analyzers/dependency/maven_parser.py
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import List, Dict

class MavenParser:
    def parse_pom(self, pom_path: Path) -> Dict:
        """解析 pom.xml 文件"""
        tree = ET.parse(pom_path)
        root = tree.getroot()
        
        # 处理 namespace
        ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
        
        dependencies = []
        for dep in root.findall('.//m:dependency', ns):
            group_id = dep.find('m:groupId', ns)
            artifact_id = dep.find('m:artifactId', ns)
            version = dep.find('m:version', ns)
            
            dependencies.append({
                'group_id': group_id.text if group_id is not None else '',
                'artifact_id': artifact_id.text if artifact_id is not None else '',
                'version': version.text if version is not None else '',
            })
        
        return {'dependencies': dependencies}

maven_parser = MavenParser()
```

- [ ] **Step 1: 实现 Maven 解析器**
- [ ] **Step 2: 创建测试用例（示例 pom.xml）**
- [ ] **Step 3: 验证解析结果**
- [ ] **Step 4: 提交 `git commit -m "feat: Maven POM 解析器"`**

---

### Task 3.2: 信创兼容性规则

**Files:**
- Create: `backend/app/rules/dependency_rules.yml`
- Create: `backend/app/analyzers/dependency/matcher.py`

```yaml
# backend/app/rules/dependency_rules.yml
category: DEPENDENCY
rules:
  - name: ORACLE_JDBC
    description: "Oracle JDBC 驱动 - 需要替换为达梦 JDBC"
    group_id: "com.oracle.*"
    artifact_id: "ojdbc*"
    severity: HIGH
    suggestion: "替换为达梦 JDBC: com.dameng:DmJdbcDriver18"
    
  - name: WEBLOGIC_API
    description: "WebLogic API - 需要替换为东方通中间件"
    group_id: "weblogic.*"
    severity: HIGH
    suggestion: "替换为东方通 TongWeb 对应 API"
    
  - name: ORACLE_UCP
    description: "Oracle UCP 连接池"
    group_id: "com.oracle.ucp"
    severity: MEDIUM
    suggestion: "替换为 HikariCP 或达梦连接池"
```

```python
# backend/app/analyzers/dependency/matcher.py
import yaml
from pathlib import Path
from typing import List, Dict
import fnmatch

class DependencyMatcher:
    def __init__(self, rules_path: Path):
        with open(rules_path) as f:
            self.rules = yaml.safe_load(f)['rules']
    
    def match(self, dependencies: List[Dict]) -> List[Dict]:
        """匹配不兼容依赖"""
        issues = []
        for dep in dependencies:
            for rule in self.rules:
                if self._matches_rule(dep, rule):
                    issues.append({
                        'dependency': dep,
                        'rule': rule['name'],
                        'severity': rule['severity'],
                        'suggestion': rule['suggestion'],
                    })
        return issues
    
    def _matches_rule(self, dep: Dict, rule: Dict) -> bool:
        group_match = fnmatch.fnmatch(dep['group_id'], rule.get('group_id', '*'))
        artifact_match = fnmatch.fnmatch(dep['artifact_id'], rule.get('artifact_id', '*'))
        return group_match and artifact_match
```

- [ ] **Step 1: 创建依赖规则 YAML**
- [ ] **Step 2: 实现规则匹配器**
- [ ] **Step 3: 编写测试验证匹配逻辑**
- [ ] **Step 4: 提交 `git commit -m "feat: 依赖兼容性规则匹配"`**

---

### Task 3.3: 依赖分析报告

**Files:**
- Create: `backend/app/analyzers/dependency/analyzer.py`

```python
# backend/app/analyzers/dependency/analyzer.py
from pathlib import Path
from typing import Dict, List
from .maven_parser import maven_parser
from .matcher import DependencyMatcher

class DependencyAnalyzer:
    def __init__(self):
        self.matcher = DependencyMatcher(Path("app/rules/dependency_rules.yml"))
    
    async def analyze(self, project_path: Path) -> Dict:
        """分析项目依赖"""
        all_dependencies = []
        all_issues = []
        
        # 扫描所有 pom.xml
        for pom_file in project_path.rglob("pom.xml"):
            result = maven_parser.parse_pom(pom_file)
            all_dependencies.extend(result['dependencies'])
            
            # 匹配问题
            issues = self.matcher.match(result['dependencies'])
            for issue in issues:
                issue['file_path'] = str(pom_file.relative_to(project_path))
            all_issues.extend(issues)
        
        return {
            'total_dependencies': len(all_dependencies),
            'incompatible_count': len(all_issues),
            'issues': all_issues,
        }
```

- [ ] **Step 1: 实现依赖分析器**
- [ ] **Step 2: 创建完整测试项目**
- [ ] **Step 3: 运行分析验证输出**
- [ ] **Step 4: 提交 `git commit -m "feat: 依赖分析引擎完成"`**

---

## Phase 4: 代码扫描引擎 (W5-6)

### Task 4.1: Java AST 解析 (javalang)

**Files:**
- Create: `backend/app/analyzers/code/java_parser.py`

```python
# backend/app/analyzers/code/java_parser.py
import javalang
from pathlib import Path
from typing import List, Dict

class JavaParser:
    def parse_file(self, file_path: Path) -> javalang.tree.CompilationUnit:
        """解析 Java 文件为 AST"""
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
        return javalang.parse.parse(content)
    
    def find_imports(self, ast: javalang.tree.CompilationUnit) -> List[str]:
        """提取所有 import 语句"""
        imports = []
        for path, node in ast:
            if isinstance(node, javalang.tree.Import):
                imports.append(node.path)
        return imports
    
    def find_class_usage(self, ast: javalang.tree.CompilationUnit, class_name: str) -> List[Dict]:
        """查找特定类的使用位置"""
        usages = []
        for path, node in ast:
            if isinstance(node, javalang.tree.MethodInvocation):
                if node.member == class_name:
                    usages.append({
                        'type': 'method_call',
                        'name': node.member,
                        'line': node.position.line if node.position else None,
                    })
            elif isinstance(node, javalang.tree.VariableDeclarator):
                if class_name in str(node.type):
                    usages.append({
                        'type': 'variable',
                        'name': class_name,
                        'line': node.position.line if node.position else None,
                    })
        return usages

java_parser = JavaParser()
```

**注意**: javalang 库对 Java 8+ 新语法支持有限，MVP 阶段聚焦基础语法。

- [ ] **Step 1: 实现 Java AST 解析**
- [ ] **Step 2: 创建测试 Java 文件**
- [ ] **Step 3: 验证 AST 解析结果**
- [ ] **Step 4: 提交 `git commit -m "feat: Java AST 解析器"`**

---

### Task 4.2: 代码规则扫描

**Files:**
- Create: `backend/app/rules/code_rules.yml`
- Create: `backend/app/analyzers/code/scanner.py`

```yaml
# backend/app/rules/code_rules.yml
category: CODE
rules:
  - name: ORACLE_CONNECTION
    description: "Oracle 数据库连接 - 使用 DriverManager"
    pattern: "DriverManager.getConnection.*oracle"
    severity: HIGH
    suggestion: "替换为达梦 JDBC URL: jdbc:dm://..."
    
  - name: FILE_PATH_WINDOWS
    description: "Windows 路径硬编码"
    pattern: "C:\\\\.*"
    severity: MEDIUM
    suggestion: "使用相对路径或配置文件"
    
  - name: CHARACTER_ENCODING
    description: "字符集硬编码"
    pattern: "GBK|GB2312"
    severity: MEDIUM
    suggestion: "使用 UTF-8"
```

```python
# backend/app/analyzers/code/scanner.py
import re
import yaml
from pathlib import Path
from typing import List, Dict
from .java_parser import java_parser

class CodeScanner:
    def __init__(self, rules_path: Path):
        with open(rules_path) as f:
            self.rules = yaml.safe_load(f)['rules']
    
    async def scan(self, project_path: Path) -> List[Dict]:
        """扫描 Java 代码"""
        issues = []
        for java_file in project_path.rglob("*.java"):
            file_issues = await self.scan_file(java_file, project_path)
            issues.extend(file_issues)
        return issues
    
    async def scan_file(self, file_path: Path, project_path: Path) -> List[Dict]:
        """扫描单个 Java 文件"""
        issues = []
        try:
            ast = java_parser.parse_file(file_path)
            
            # 基于规则扫描
            with open(file_path, 'r') as f:
                content = f.read()
            
            for rule in self.rules:
                matches = re.finditer(rule['pattern'], content, re.MULTILINE)
                for match in matches:
                    line_num = content[:match.start()].count('\n') + 1
                    issues.append({
                        'file_path': str(file_path.relative_to(project_path)),
                        'line_number': line_num,
                        'rule': rule['name'],
                        'severity': rule['severity'],
                        'suggestion': rule['suggestion'],
                        'code': match.group(0),
                    })
        except Exception as e:
            # javalang 解析失败，记录警告
            pass
        
        return issues
```

- [ ] **Step 1: 实现代码扫描器**
- [ ] **Step 2: 创建测试 Java 项目**
- [ ] **Step 3: 验证扫描结果**
- [ ] **Step 4: 提交 `git commit -m "feat: 代码扫描引擎完成"`**

---

## Phase 5: SQL 解析引擎 (W7-9)

### Task 5.1: ANTLR4 环境搭建

**Files:**
- Create: `backend/antlr/PLSQLLexer.g4`
- Create: `backend/antlr/PLSQLParser.g4`
- Create: `backend/app/analyzers/sql/antlr_setup.py`

**命令**:
```bash
# 安装 ANTLR4 工具
pip install antlr4-tools==0.2.1
pip install antlr4-python3-runtime==4.13.1

# 下载 PL/SQL 语法文件（从社区）
# https://github.com/antlr/antlr4/blob/master/runtime/Python3/src/antlr4/
# 或使用 teocci/antlr4-plsql-grammar

# 生成 Python 解析器
antlr4 -Dlanguage=Python3 -o backend/app/analyzers/sql/generated -visitor backend/antlr/PLSQL*.g4
```

- [ ] **Step 1: 安装 ANTLR4 工具**
- [ ] **Step 2: 下载 PL/SQL 语法文件**
- [ ] **Step 3: 生成 Python 解析器代码**
- [ ] **Step 4: 验证生成文件**
- [ ] **Step 5: 提交 `git commit -m "feat: ANTLR4 环境搭建"`**

---

### Task 5.2: SQL AST 解析器

**Files:**
- Create: `backend/app/analyzers/sql/parser.py`

```python
# backend/app/analyzers/sql/parser.py
from antlr4 import *
from app.analyzers.sql.generated.PLSQLLexer import PLSQLLexer
from app.analyzers.sql.generated.PLSQLParser import PLSQLParser
from app.analyzers.sql.generated.PLSQLParserVisitor import PLSQLParserVisitor

class SQLParser:
    def parse(self, sql_text: str) -> PLSQLParser.Sql_statementContext:
        """解析 SQL 为 AST"""
        input_stream = InputStream(sql_text)
        lexer = PLSQLLexer(input_stream)
        stream = CommonStream(lexer)
        parser = PLSQLParser(stream)
        
        # 解析为 AST
        tree = parser.sql_statement()
        return tree
    
    def visit(self, tree: ParserRuleContext, visitor: PLSQLParserVisitor):
        """访问 AST 节点"""
        return visitor.visit(tree)
```

- [ ] **Step 1: 实现 SQL 解析器**
- [ ] **Step 2: 创建测试 SQL 语句**
- [ ] **Step 3: 验证 AST 结构**
- [ ] **Step 4: 提交 `git commit -m "feat: SQL AST 解析器"`**

---

### Task 5.3: Oracle 语法识别

**Files:**
- Create: `backend/app/analyzers/sql/oracle_detector.py`

```python
# backend/app/analyzers/sql/oracle_detector.py
from app.analyzers.sql.parser import SQLParser
from app.analyzers.sql.generated.PLSQLParserVisitor import PLSQLParserVisitor

class OracleDetector(PLSQLParserVisitor):
    """检测 Oracle 特有语法"""
    
    def __init__(self):
        self.issues = []
        self.oracle_features = {
            'CONNECT_BY': False,
            'DECODE': False,
            'NVL': False,
            'ROWNUM': False,
            'SYSDATE': False,
        }
    
    def visitFunction_call(self, ctx):
        func_name = ctx.function_name().getText().upper()
        if func_name == 'DECODE':
            self.oracle_features['DECODE'] = True
            self.issues.append({
                'type': 'ORACLE_FUNCTION',
                'function': 'DECODE',
                'suggestion': '转换为 CASE WHEN',
            })
        elif func_name == 'NVL':
            self.oracle_features['NVL'] = True
        return self.visitChildren(ctx)
    
    def visitConnect_by(self, ctx):
        self.oracle_features['CONNECT_BY'] = True
        self.issues.append({
            'type': 'HIERARCHICAL_QUERY',
            'suggestion': '转换为 WITH RECURSIVE CTE',
        })
```

- [ ] **Step 1: 实现 Oracle 语法检测器**
- [ ] **Step 2: 创建测试 SQL（包含 Oracle 语法）**
- [ ] **Step 3: 验证检测结果**
- [ ] **Step 4: 提交 `git commit -m "feat: Oracle 语法识别"`**

---

## Phase 6: 存储过程转换引擎 (W10-12)

### Task 6.1: AST 转换器

**Files:**
- Create: `backend/app/analyzers/sql/transformer.py`

```python
# backend/app/analyzers/sql/transformer.py
from app.analyzers.sql.generated.PLSQLParserVisitor import PLSQLParserVisitor
import re

class SQLTransformer(PLSQLParserVisitor):
    """AST 级 SQL 转换"""
    
    def __init__(self, target_db: str = "DAMENG"):
        self.target_db = target_db
        self.transformations = []
    
    def visitFunction_call(self, ctx):
        func_name = ctx.function_name().getText().upper()
        
        # DECODE → CASE WHEN
        if func_name == 'DECODE':
            new_sql = self._transform_decode(ctx)
            self.transformations.append({
                'original': ctx.getText(),
                'transformed': new_sql,
                'rule': 'DECODE_TO_CASE',
            })
            return new_sql
        
        # NVL → COALESCE (可选，达梦兼容 NVL)
        elif func_name == 'NVL' and self.target_db == 'OCEANBASE':
            new_sql = self._transform_nvl(ctx)
            self.transformations.append({
                'original': ctx.getText(),
                'transformed': new_sql,
                'rule': 'NVL_TO_COALESCE',
            })
            return new_sql
        
        return self.visitChildren(ctx)
    
    def _transform_decode(self, ctx) -> str:
        """将 DECODE 转换为 CASE WHEN"""
        # 简化实现，实际需要解析所有参数
        return "CASE WHEN ... END"
    
    def _transform_nvl(self, ctx) -> str:
        """将 NVL 转换为 COALESCE"""
        args = ctx.arguments().getText()
        return f"COALESCE({args})"
```

- [ ] **Step 1: 实现 AST 转换器**
- [ ] **Step 2: 创建测试用例**
- [ ] **Step 3: 验证转换结果**
- [ ] **Step 4: 提交 `git commit -m "feat: AST 转换器"`**

---

### Task 6.2: 存储过程解析

**Files:**
- Create: `backend/app/analyzers/plsql/procedure_parser.py`

```python
# backend/app/analyzers/plsql/procedure_parser.py
from app.analyzers.sql.parser import SQLParser

class ProcedureParser:
    def parse_procedure(self, plsql_text: str) -> Dict:
        """解析存储过程"""
        parser = SQLParser()
        tree = parser.parse(plsql_text)
        
        # 提取存储过程信息
        return {
            'name': self._extract_name(plsql_text),
            'parameters': self._extract_parameters(plsql_text),
            'body': plsql_text,
            'dependencies': self._extract_dependencies(plsql_text),
        }
    
    def _extract_name(self, text: str) -> str:
        import re
        match = re.search(r'(?:CREATE\s+)?(?:OR\s+REPLACE\s+)?(?:PROCEDURE|FUNCTION)\s+(\w+)', text, re.IGNORECASE)
        return match.group(1) if match else 'UNKNOWN'
```

- [ ] **Step 1: 实现存储过程解析**
- [ ] **Step 2: 创建测试存储过程**
- [ ] **Step 3: 验证解析结果**
- [ ] **Step 4: 提交 `git commit -m "feat: 存储过程解析器"`**

---

### Task 6.3: 转换报告生成

**Files:**
- Create: `backend/app/analyzers/plsql/converter.py`

```python
# backend/app/analyzers/plsql/converter.py
from .procedure_parser import ProcedureParser
from ..sql.transformer import SQLTransformer

class PLSQLConverter:
    def __init__(self, target_db: str = "DAMENG"):
        self.parser = ProcedureParser()
        self.transformer = SQLTransformer(target_db)
    
    def convert(self, plsql_text: str) -> Dict:
        """转换存储过程"""
        # 解析
        proc_info = self.parser.parse_procedure(plsql_text)
        
        # 转换
        transformed_sql = self.transformer.visit(plsql_text)
        
        return {
            'original': plsql_text,
            'transformed': transformed_sql,
            'transformations': self.transformer.transformations,
            'warnings': self._generate_warnings(proc_info),
        }
    
    def _generate_warnings(self, proc_info: Dict) -> List[str]:
        """生成人工审核警告"""
        warnings = []
        if 'PRAGMA AUTONOMOUS_TRANSACTION' in proc_info['body']:
            warnings.append("自治事务需要人工审核")
        if 'PIPELINED' in proc_info['body']:
            warnings.append("管道函数需要人工审核")
        if 'REF CURSOR' in proc_info['body']:
            warnings.append("REF CURSOR 需要人工审核")
        return warnings
```

- [ ] **Step 1: 实现转换器**
- [ ] **Step 2: 创建完整测试用例**
- [ ] **Step 3: 验证转换输出**
- [ ] **Step 4: 提交 `git commit -m "feat: 存储过程转换引擎完成"`**

---

## Phase 7: 报告导出模块 (W13)

### Task 7.1: PDF 报告生成

**Files:**
- Create: `backend/app/services/report.py`

```python
# backend/app/services/report.py
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.platypus import SimpleDocTemplate, Table, Paragraph, Spacer
from reportlab.lib.styles import getSampleStyleSheet
from io import BytesIO

class ReportService:
    def generate_pdf(self, project_name: str, analysis_results: Dict) -> bytes:
        """生成 PDF 报告"""
        buffer = BytesIO()
        doc = SimpleDocTemplate(buffer, pagesize=A4)
        styles = getSampleStyleSheet()
        
        elements = []
        
        # 标题
        elements.append(Paragraph(f"信创改造分析报告 - {project_name}", styles['Heading1']))
        elements.append(Spacer(1, 20))
        
        # 概要
        elements.append(Paragraph("改造概要", styles['Heading2']))
        elements.append(Paragraph(f"总依赖数：{analysis_results['dependency_count']}", styles['Normal']))
        elements.append(Paragraph(f"不兼容依赖：{analysis_results['incompatible_count']}", styles['Normal']))
        elements.append(Spacer(1, 20))
        
        # 问题列表
        elements.append(Paragraph("需要改造的依赖", styles['Heading2']))
        table_data = [['依赖', '严重程度', '建议']]
        for issue in analysis_results['issues']:
            table_data.append([
                f"{issue['group_id']}:{issue['artifact_id']}",
                issue['severity'],
                issue['suggestion'],
            ])
        table = Table(table_data)
        table.setStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.grey),
            ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
            ('GRID', (0, 0), (-1, -1), 1, colors.black),
        ])
        elements.append(table)
        
        doc.build(elements)
        return buffer.getvalue()
```

- [ ] **Step 1: 实现 PDF 生成服务**
- [ ] **Step 2: 创建测试报告**
- [ ] **Step 3: 验证 PDF 格式**
- [ ] **Step 4: 提交 `git commit -m "feat: PDF 报告导出"`**

---

## Phase 8: Web 前端 (W14-15)

### Task 8.1: Vue3 项目初始化

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.ts`
- Create: `frontend/src/main.ts`
- Create: `frontend/src/App.vue`

```bash
# 创建前端项目
cd frontend
npm create vite@latest . -- --template vue-ts
npm install element-plus @element-plus/icons-vue echarts axios
npm install vue-router pinia
```

- [ ] **Step 1: 创建 Vue3 项目**
- [ ] **Step 2: 安装依赖**
- [ ] **Step 3: 验证运行 `npm run dev`**
- [ ] **Step 4: 提交 `git commit -m "feat: 前端项目初始化"`**

---

### Task 8.2: 项目列表页面

**Files:**
- Create: `frontend/src/views/ProjectList.vue`
- Create: `frontend/src/router/index.ts`
- Create: `frontend/src/api/project.ts`

```vue
<!-- frontend/src/views/ProjectList.vue -->
<template>
  <div class="project-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>项目列表</span>
          <el-button type="primary" @click="createProject">新建项目</el-button>
        </div>
      </template>
      
      <el-table :data="projects" v-loading="loading">
        <el-table-column prop="name" label="项目名称" />
        <el-table-column prop="source_type" label="类型" />
        <el-table-column prop="status" label="状态">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="created_at" label="创建时间" />
        <el-table-column label="操作">
          <template #default="{ row }">
            <el-button size="small" @click="viewProject(row)">查看</el-button>
            <el-button size="small" @click="analyzeProject(row)">分析</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getProjects } from '@/api/project'

const projects = ref([])
const loading = ref(false)

const fetchProjects = async () => {
  loading.value = true
  try {
    projects.value = await getProjects()
  } finally {
    loading.value = false
  }
}

onMounted(fetchProjects)
</script>
```

- [ ] **Step 1: 实现项目列表页面**
- [ ] **Step 2: 创建 API 客户端**
- [ ] **Step 3: 验证页面显示**
- [ ] **Step 4: 提交 `git commit -m "feat: 项目列表页面"`**

---

### Task 8.3: 分析结果页面

**Files:**
- Create: `frontend/src/views/AnalysisResult.vue`
- Create: `frontend/src/components/DependencyChart.vue`

```vue
<!-- frontend/src/views/AnalysisResult.vue -->
<template>
  <div class="analysis-result">
    <el-tabs>
      <el-tab-pane label="依赖分析">
        <dependency-chart :data="analysisData.dependency" />
      </el-tab-pane>
      <el-tab-pane label="代码扫描">
        <code-issues :issues="analysisData.code" />
      </el-tab-pane>
      <el-tab-pane label="SQL 转换">
        <sql-conversion :data="analysisData.sql" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
```

- [ ] **Step 1: 实现结果页面**
- [ ] **Step 2: 创建图表组件**
- [ ] **Step 3: 验证数据显示**
- [ ] **Step 4: 提交 `git commit -m "feat: 分析结果页面"`**

---

## Phase 9: 集成测试 (W16)

### Task 9.1: E2E 测试

**Files:**
- Create: `tests/e2e/test_full_flow.py`

```python
# tests/e2e/test_full_flow.py
import pytest
from httpx import AsyncClient

@pytest.mark.asyncio
async def test_full_analysis_flow():
    """完整分析流程测试"""
    async with AsyncClient(base_url="http://localhost:8000") as client:
        # 1. 登录
        login_resp = await client.post("/api/v1/auth/login", json={
            "username": "admin",
            "password": "admin123"
        })
        token = login_resp.json()["access_token"]
        
        # 2. 创建项目
        headers = {"Authorization": f"Bearer {token}"}
        project_resp = await client.post("/api/v1/projects/", files={...}, headers=headers)
        project_id = project_resp.json()["id"]
        
        # 3. 创建分析任务
        task_resp = await client.post(f"/api/v1/projects/{project_id}/tasks", json={
            "task_type": "DEPENDENCY"
        }, headers=headers)
        task_id = task_resp.json()["id"]
        
        # 4. 等待任务完成
        # ...轮询任务状态
        
        # 5. 验证结果
        # ...
```

- [ ] **Step 1: 编写 E2E 测试**
- [ ] **Step 2: 运行测试 `pytest tests/e2e/`**
- [ ] **Step 3: 修复问题**
- [ ] **Step 4: 提交 `git commit -m "test: E2E 测试"`**

---

### Task 9.2: 性能测试

**Files:**
- Create: `tests/performance/locustfile.py`

```python
# tests/performance/locustfile.py
from locust import HttpUser, task, between

class AnalysisUser(HttpUser):
    wait_time = between(1, 3)
    
    @task
    def view_projects(self):
        self.client.get("/api/v1/projects")
    
    @task(3)
    def view_analysis_results(self):
        self.client.get("/api/v1/tasks/test-id/results")
```

- [ ] **Step 1: 编写性能测试**
- [ ] **Step 2: 运行 `locust -f tests/performance/locustfile.py`**
- [ ] **Step 3: 优化性能瓶颈**
- [ ] **Step 4: 提交 `git commit -m "test: 性能测试"`**

---

## 总结

本实现计划共 9 个 Phase，35+ 个 Task，按 16 周周期规划。

**关键里程碑**:
- W2: 框架就绪（M1）
- W6: 代码扫描完成（M4）
- W12: 核心功能完成（M6）
- W16: MVP 发布（M9）

**风险缓解**:
- javalang 限制 → MVP 聚焦 Java 8 基础语法
- W3-W4 紧张 → 实际执行合并为 2 周
- 多数据库范围 → 优先达梦，其他 Phase 2
- Celery 复杂 → MVP 用 asyncio，Phase 2 升级

**下一步**: 使用 `subagent-driven-development` skill 或 `executing-plans` skill 开始执行 Task 1.1
