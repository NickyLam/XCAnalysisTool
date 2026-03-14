# 信创改造分析平台设计文档

**版本**: 3.0  
**日期**: 2026-03-14  
**状态**: Draft  
**作者**: Sisyphus  
**审查状态**: 根据审查意见修订 + 技术栈调整为 Java  
**架构决策**: 方案 C - 纯 Java 后端

---

## 1. 概述

### 1.1 项目背景

银行数据类系统信创改造分析平台是一个面向银行内部技术团队的分析工具，用于评估现有银行系统（主要是 Java 技术栈 + Oracle 数据库）在迁移到信创环境（国产芯片 + 操作系统 + 数据库 + 中间件）时的改造范围、工作量和风险。

### 1.2 项目目标

构建一个 Web 应用平台，能够：
- 分析应用代码、数据库脚本、配置文件的信创兼容性
- 提供存储过程自动转换建议
- 生成详细的改造评估报告和可视化分析图
- 支持多目标技术栈选择（达梦/人大金仓/OceanBase 等）

### 1.3 用户群体

**主要用户**: 银行内部技术团队

**使用场景**:
- 技术评估：评估系统改造的可行性
- 工作量估算：为项目立项提供依据
- 改造指导：生成具体的代码修改清单

---

## 2. 需求范围

### 2.1 分析维度

| 维度 | 分析内容 | 优先级 |
|------|----------|--------|
| **应用改造** | 依赖兼容性、代码扫描、配置分析 | P0 |
| **数据库改造** | SQL 语法分析、存储过程转换、数据类型映射 | P0 |
| **硬件服务器** | 架构兼容性（x86→ARM）、OS 适配 | P1 |
| **中间件** | WebLogic→东方通等替换分析 | P1 |

### 2.2 输入方式

- **Git 仓库**：输入 Git URL，平台拉取分析
- **构建产物**：上传 jar/war 包，反编译分析
- **源码包**：上传 zip/tar 格式源码

### 2.3 输出形式

- **在线查看**：Web 界面展示分析结果，支持交互钻取
- **报告导出**：生成 PDF 格式正式报告

### 2.4 评估维度

- 代码修改量（文件数、代码行数）
- 人天估算（基于复杂度规则）
- 风险等级（高/中/低）
- 改造优先级建议

---

## 3. 系统架构

### 3.1 架构选择

**架构模式**: 单体架构 + 模块化设计

**选择理由**:
- 单人开发，降低运维复杂度
- 19 周完整开发周期（方案 C）
- Java 技术栈彻底解决 Java 版本支持问题
- 设计良好的单体日后可以拆分为微服务

### 3.2 技术架构（方案 C - 纯 Java 后端）

```
┌─────────────────────────────────────────────────────────────────┐
│                        前端 (Vue3 + TypeScript)                  │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌──────────┐ │
│  │ 项目管理    │ │ 分析结果    │ │ 可视化图    │ │ 报告导出  │ │
│  └─────────────┘ └─────────────┘ └─────────────┘ └──────────┘ │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│              后端 (Spring Boot 3.2 + Java 21)                    │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  Security Layer (认证、授权、审计)                        │  │
│  │  - Spring Security + JWT                                  │  │
│  │  - RBAC Authorization                                     │  │
│  │  - Audit Logger (AOP)                                     │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  API Layer (REST Controller)                              │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Core Services                                            │  │
│  │  - 项目管理 Service                                        │  │
│  │  - 任务调度 Service (@Async / Quartz)                     │  │
│  │  - 报告生成 Service                                       │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Analysis Engine (分析引擎 - 核心)                        │  │
│  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐        │  │
│  │  │ 依赖分析    │ │ 代码扫描    │ │ 数据库分析  │        │  │
│  │  │ Analyzer    │ │ Scanner     │ │ + PL/SQL    │        │  │
│  │  │ (Maven/     │ │ (JavaParser)│ │   转换引擎  │        │  │
│  │  │  Gradle)    │ │             │ │   (ANTLR4)  │        │  │
│  │  └─────────────┘ └─────────────┘ └─────────────┘        │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Rule Engine (规则引擎)                                   │  │
│  │  - 预置规则库 (YAML + Java 实现)                           │  │
│  │  - AST Transformer (JavaParser)                          │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        ▼                     ▼                     ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  PostgreSQL   │    │   MinIO       │    │  Redis        │
│  元数据存储    │    │   文件存储    │    │  任务队列     │
└───────────────┘    └───────────────┘    └───────────────┘
```

### 3.3 技术栈选型（方案 C）

| 层次 | 技术选型 | 理由 |
|------|----------|------|
| **前端** | Vue3 + TypeScript + Element Plus | 开发效率高，组件丰富 |
| **可视化** | ECharts | 成熟的图表库，支持复杂关系图 |
| **后端** | Spring Boot 3.2 + Java 21 | 银行主流技术栈，完整 Java 支持 |
| **认证** | Spring Security + JWT | 银行安全标准，生态成熟 |
| **SQL 解析** | ANTLR4 + PL/SQL Grammar | 工业级 Parser 生成器 |
| **Java 代码分析** | **JavaParser 3.26+** | Java 1-25 完整支持，活跃维护 |
| **依赖分析** | Maven Model + Gradle Tooling | 原生支持，无解析限制 |
| **任务调度** | @Async + Quartz | Spring 生态，简单可靠 |
| **报告导出** | Apache PDFBox + iText | Java 成熟 PDF 库 |
| **数据库** | PostgreSQL | 开源，功能强大，JSONB 支持 |
| **文件存储** | MinIO | S3 兼容，部署简单 |
| **缓存** | Redis | 任务状态缓存 + 消息队列 |

### 3.4 Java 版本策略（关键设计）

#### 3.4.1 平台版本 vs 目标版本

**核心原则**: 平台 Java 版本 ≠ 目标系统 Java 版本

| 组件 | Java 版本 | 说明 |
|------|----------|------|
| **平台运行时** | Java 21 (LTS) | Spring Boot 3.2 要求 |
| **分析目标** | Java 8/11/17/21 | 通过 JavaParser 配置支持 |
| **解析引擎** | JavaParser 3.26+ | 支持 Java 1-25 |

#### 3.4.2 版本检测与配置

```java
@Service
public class JavaVersionDetectionService {
    
    /**
     * 检测目标项目的 Java 版本（优先级从高到低）
     */
    public LanguageLevel detect(Path projectPath) {
        // 1. 检测 pom.xml
        Integer mavenVersion = detectFromPom(projectPath);
        if (mavenVersion != null) {
            return mapToLanguageLevel(mavenVersion);
        }
        
        // 2. 检测 build.gradle
        Integer gradleVersion = detectFromGradle(projectPath);
        if (gradleVersion != null) {
            return mapToLanguageLevel(gradleVersion);
        }
        
        // 3. 代码特征启发式检测
        return heuristicDetection(projectPath);
    }
    
    /**
     * 从 pom.xml 检测
     */
    private Integer detectFromPom(Path projectPath) {
        Path pomFile = projectPath.resolve("pom.xml");
        if (!Files.exists(pomFile)) {
            return null;
        }
        
        try {
            Document doc = parseXml(pomFile);
            
            // 读取 maven.compiler.source
            String source = xpath(doc, 
                "/project/properties/maven.compiler.source");
            String target = xpath(doc, 
                "/project/properties/maven.compiler.target");
            
            String version = source != null ? source : target;
            return version != null ? parseVersion(version) : null;
            
        } catch (Exception e) {
            log.warn("Failed to parse pom.xml", e);
            return null;
        }
    }
    
    /**
     * 代码特征检测
     */
    private LanguageLevel heuristicDetection(Path projectPath) {
        // 检测 Java 21 特征：Records
        if (containsPattern(projectPath, 
            "\\brecord\\s+\\w+\\s*\\([^)]*\\)")) {
            return JAVA_16;
        }
        // 检测 Java 17 特征：Sealed Classes
        if (containsPattern(projectPath, 
            "\\bsealed\\s+class|\\bpermits\\b")) {
            return JAVA_17;
        }
        // 检测 Java 14 特征：Switch Expressions
        if (containsPattern(projectPath, 
            "\\bswitch\\s*\\([^)]+\\)\\s*\\{[^}]*->")) {
            return JAVA_14;
        }
        // 检测 Java 13 特征：Text Blocks
        if (containsPattern(projectPath, 
            "\"\"\"[^\"]*\"\"\"")) {
            return JAVA_13;
        }
        
        // 默认返回 Java 8（最安全）
        return JAVA_8;
    }
}
```

#### 3.4.3 JavaParser 配置

```java
@Service
public class JavaParserService {
    
    @Autowired
    private JavaVersionDetectionService versionDetector;
    
    /**
     * 为项目创建配置正确的解析器
     */
    public JavaParser createParserForProject(Path projectPath) {
        // 检测目标 Java 版本
        LanguageLevel targetVersion = versionDetector.detect(projectPath);
        log.info("Detected Java version: {} for project {}", 
            targetVersion, projectPath.getFileName());
        
        // 配置 JavaParser
        ParserConfiguration config = new ParserConfiguration();
        config.setLanguageLevel(targetVersion);
        config.setStoreTokens(true);
        config.setCommentAttachable(true);
        
        // 配置 Symbol Solver（需要类型信息时）
        CombinedTypeSolver typeSolver = new CombinedTypeSolver(
            new ReflectionTypeSolver(),
            new JavaParserTypeSolver(Paths.get("path-to-source"))
        );
        config.setSymbolResolver(
            new JavaSymbolSolver(typeSolver)
        );
        
        return new JavaParser(config);
    }
}
```

### 3.5 安全设计

#### 3.5.1 认证与授权

```
┌─────────────────────────────────────────────────────────────┐
│                    认证授权流程                              │
│                                                              │
│  ┌──────────┐     ┌──────────┐     ┌──────────┐            │
│  │  用户登录 │ ──→ │ JWT 签发 │ ──→ │ 请求携带  │            │
│  │ (Spring   │     │ (Spring   │     │  Token    │            │
│  │  Security)│     │  Security)│     │           │            │
│  └──────────┘     └──────────┘     └──────────┘            │
│                                          │                   │
│                                          ▼                   │
│                                    ┌──────────┐             │
│                                    │  权限验证 │             │
│                                    │  (RBAC)   │             │
│                                    └──────────┘             │
└─────────────────────────────────────────────────────────────┘

角色定义:
- Admin: 系统管理员（用户管理、规则配置）
- Analyst: 分析师（创建项目、查看报告）
- Viewer: 只读用户（仅查看报告）
```

#### 3.5.2 审计日志

所有关键操作记录审计日志（使用 Spring AOP）：

```java
@Aspect
@Component
public class AuditAspect {
    
    @Around("@annotation(auditable)")
    public Object logAudit(ProceedingJoinPoint pjp, Auditable auditable) 
            throws Throwable {
        AuditLog log = AuditLog.builder()
            .userId(SecurityContextHolder.getUserId())
            .action(auditable.action())
            .resourceType(auditable.resourceType())
            .requestIp(getRequestIp())
            .userAgent(getUserAgent())
            .startTime(System.currentTimeMillis())
            .build();
        
        try {
            Object result = pjp.proceed();
            log.setStatus("SUCCESS");
            return result;
        } catch (Exception e) {
            log.setStatus("FAILURE");
            log.setErrorMessage(e.getMessage());
            throw e;
        } finally {
            log.setEndTime(System.currentTimeMillis());
            auditLogRepository.save(log);
        }
    }
}
```

#### 3.5.3 输入验证

| 输入类型 | 验证规则 | 限制 |
|----------|----------|------|
| Git URL | 格式验证 + 白名单域名 | 仅允许内网 Git |
| 文件上传 | MIME 类型 + 扩展名 | 最大 500MB |
| Zip 文件 | 解压前扫描 | 防 Zip 炸弹（最大膨胀率 10 倍） |
| API 参数 | Bean Validation | JSR-380 (@NotNull, @Size 等) |

---

## 4. 核心模块设计

### 4.1 存储过程转换引擎（核心）

这是平台的核心功能，使用 ANTLR4 实现真正的 AST 级解析。

#### 4.1.1 技术选型

**为什么使用 ANTLR4？**
- 支持 PL/SQL 完整语法（社区有成熟 grammar 文件）
- 生成 Java 运行时，无缝集成
- 提供 AST 遍历接口（Listener/Visitor 模式）
- 工业级验证，Oracle SQL Developer 也使用 ANTLR

#### 4.1.2 引擎架构

```
┌─────────────────────────────────────────────────────────────┐
│                    存储过程转换引擎 (ANTLR4)                 │
│                                                              │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐       │
│  │ PL/SQL.g4   │ → │ ANTLR 生成  │ → │ Java        │       │
│  │ 语法文件    │   │ Lexer/Parser│   │ 运行时      │       │
│  └─────────────┘   └─────────────┘   └─────────────┘       │
│                                              │                │
│                                              ▼               │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐       │
│  │ 目标 SQL    │ ← │ 代码生成器  │ ← │ AST         │       │
│  │ (达梦/金仓)  │   │ (Generator) │   │ Transformer │       │
│  └─────────────┘   └─────────────┘   └─────────────┘       │
│                                              ▲                │
│                                              │               │
│                               ┌──────────────────────────┐  │
│                               │   转换规则库 (YAML)       │  │
│                               │   基于 AST 节点类型匹配     │  │
│                               │   而非正则表达式          │  │
│                               └──────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

#### 4.1.3 转换规则分类与覆盖率

**MVP 支持语法（80% 覆盖率定义）**

| 规则类别 | 支持 | 不支持 | 覆盖估算 |
|----------|------|--------|----------|
| **基础 SQL** | SELECT/INSERT/UPDATE/DELETE | MERGE | 95% |
| **函数** | NVL/DECODE/SUBSTR/INSTR | 自定义包函数 | 85% |
| **流程控制** | IF-ELSE/CASE | GOTO | 90% |
| **游标** | 隐式游标/简单显式游标 | REF CURSOR 参数 | 70% |
| **异常处理** | EXCEPTION 基础 | PRAGMA | 60% |
| **递归查询** | CONNECT BY | 复杂层级 | 75% |
| **包/过程** | 简单存储过程 | 包、对象类型 | 50% |

**明确不支持的语法（标记为"需人工审核"）**
- 自治事务（PRAGMA AUTONOMOUS_TRANSACTION）
- 对象类型和对象表
- 管道表函数（PIPELINED FUNCTION）
- 动态 SQL（EXECUTE IMMEDIATE）复杂场景
- DBMS_*包的高级功能

#### 4.1.4 转换策略

1. **第一阶段**（W1-8）: 基于 AST 的规则转换，覆盖上表支持语法
2. **第二阶段**（W9-12）: 复杂语法支持 + 人工审核标记
3. **输出**: 转换后的 SQL + 修改建议列表 + 无法自动转换的告警清单

### 4.2 依赖分析引擎

```
输入：pom.xml / build.gradle / jar 文件
  │
  ▼
┌─────────────────┐
│  依赖解析器     │
│  - Maven Model  │
│  - Gradle       │
│    Tooling API  │
│  - Jar Analyzer │
└─────────────────┘
  │
  ▼
┌─────────────────┐
│  兼容性规则匹配  │
│  - Oracle JDBC  │
│  - WebLogic API │
│  - 其他中间件    │
└─────────────────┘
  │
  ▼
┌─────────────────┐
│  替换建议生成    │
│  - 达梦 JDBC     │
│  - 东方通中间件  │
└─────────────────┘
```

### 4.3 代码扫描引擎（JavaParser）

```
输入：Java 源代码
  │
  ▼
┌─────────────────┐
│  AST 解析器      │
│  (JavaParser)   │
│  - Java 1-25    │
│  - SymbolSolver │
└─────────────────┘
  │
  ▼
┌─────────────────┐
│  规则匹配引擎    │
│  - Oracle API   │
│  - 硬编码检查   │
│  - 路径检查     │
│  - 字符集检查   │
└─────────────────┘
  │
  ▼
┌─────────────────┐
│  问题报告生成    │
└─────────────────┘
```

### 4.4 规则引擎设计（基于 AST）

**重要**: 不再使用正则表达式，改为基于 AST 节点类型的转换。

```java
/**
 * JavaParser Visitor 实现 AST 级转换
 */
public class OracleToDamengTransformer extends VoidVisitorAdapter<Void> {
    
    private final List<Transformation> transformations = new ArrayList<>();
    
    @Override
    public void visit(MethodCallExpr call, Void arg) {
        super.visit(call, arg);
        
        // NVL → COALESCE（可选，达梦兼容 NVL）
        if ("NVL".equalsIgnoreCase(call.getNameAsString())) {
            call.setName("COALESCE");
            transformations.add(Transformation.builder()
                .original("NVL(...)")
                .transformed("COALESCE(...)")
                .rule("NVL_TO_COALESCE")
                .line(call.getBegin().map(Position::getLine).orElse(0))
                .build());
        }
        
        // DECODE → CASE WHEN
        if ("DECODE".equalsIgnoreCase(call.getNameAsString())) {
            Expression caseExpr = transformDecodeToCase(call);
            call.replace(caseExpr);
            transformations.add(Transformation.builder()
                .original("DECODE(...)")
                .transformed("CASE WHEN ...")
                .rule("DECODE_TO_CASE")
                .line(call.getBegin().map(Position::getLine).orElse(0))
                .build());
        }
    }
    
    /**
     * CONNECT BY → WITH RECURSIVE CTE
     */
    public void visit(Query query, Void arg) {
        if (query instanceof SelectExpr) {
            SelectExpr select = (SelectExpr) query;
            if (select.getConnectBy().isPresent()) {
                // 转换为 CTE
                WithClause cte = transformConnectByToCTE(select);
                transformations.add(Transformation.builder()
                    .original("CONNECT BY")
                    .transformed("WITH RECURSIVE")
                    .rule("CONNECT_BY_TO_CTE")
                    .build());
            }
        }
        super.visit(query, arg);
    }
}
```

### 4.5 任务调度架构

```
┌─────────────────────────────────────────────────────────────┐
│                    任务调度架构 (@Async)                     │
│                                                              │
│  ┌──────────┐     ┌──────────┐     ┌──────────┐            │
│  │  API 服务  │ ──→ │  Task     │ ←── │ @Async     │            │
│  │ (Spring   │     │  Repository│     │ Executor   │            │
│  │  Boot)    │     │            │     │            │            │
│  └──────────┘     └──────────┘     └──────────┘            │
│                              │              │                │
│                              ▼              ▼               │
│                        ┌──────────┐  ┌──────────┐          │
│                        │  任务状态 │  │  分析结果 │          │
│                        │  (DB)     │  │  (DB)     │          │
│                        └──────────┘  └──────────┘          │
└─────────────────────────────────────────────────────────────┘

并发控制:
- ThreadPoolTaskExecutor: 核心线程数 = CPU 核心数
- 单项目最大并发任务数：3
- 单任务最大执行时间：30 分钟（@Timeout）
- 失败重试：最多 2 次（Spring Retry）
```

---

## 5. 数据库设计

### 5.1 核心表结构

```sql
-- 用户表
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(100) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'ANALYST',  -- ADMIN/ANALYST/VIEWER
    department VARCHAR(100),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 项目管理
CREATE TABLE projects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    git_url VARCHAR(500),
    upload_path VARCHAR(500),
    source_type VARCHAR(50),  -- GIT/JAR/SOURCE
    status VARCHAR(50),       -- CREATED/ANALYZING/COMPLETED/FAILED
    target_database VARCHAR(50),  -- DAMENG/KINGBASE/OCEANBASE
    target_os VARCHAR(50),        -- KYLIN/UOS
    target_chip VARCHAR(50),      -- KUNPENG/HYGON
    java_version VARCHAR(20),     -- 检测到的 Java 版本
    created_by UUID REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 分析任务
CREATE TABLE analysis_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID REFERENCES projects(id),
    task_type VARCHAR(50) NOT NULL,  -- DEPENDENCY/CODE/SQL/HARDWARE
    status VARCHAR(50),              -- PENDING/RUNNING/COMPLETED/FAILED
    progress INTEGER DEFAULT 0,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    result_summary JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP,
    completed_at TIMESTAMP
);

-- 转换规则
CREATE TABLE transformation_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category VARCHAR(50) NOT NULL,   -- SQL/FUNCTION/DATATYPE/HARDWARE
    name VARCHAR(255) NOT NULL,
    rule_config JSONB,               -- YAML/JSON 配置
    target_db VARCHAR(50),           -- DAMENG/KINGBASE/OCEANBASE
    severity VARCHAR(20),            -- HIGH/MEDIUM/LOW
    enabled BOOLEAN DEFAULT true,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 分析结果详情
CREATE TABLE analysis_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID REFERENCES analysis_tasks(id),
    file_path VARCHAR(500),
    line_number INTEGER,
    column_number INTEGER,
    issue_type VARCHAR(100),
    issue_category VARCHAR(50),      -- DEPENDENCY/CODE/SQL/CONFIG
    severity VARCHAR(20),            -- HIGH/MEDIUM/LOW
    original_code TEXT,
    transformed_code TEXT,
    suggestion TEXT,
    metadata JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 报告生成记录
CREATE TABLE reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID REFERENCES projects(id),
    report_type VARCHAR(50),         -- PDF/HTML
    file_path VARCHAR(500),
    generated_by UUID REFERENCES users(id),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 审计日志表
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50),
    resource_id UUID,
    request_ip VARCHAR(50),
    user_agent TEXT,
    status VARCHAR(20),              -- SUCCESS/FAILURE
    details JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建索引
CREATE INDEX idx_tasks_project ON analysis_tasks(project_id);
CREATE INDEX idx_tasks_status ON analysis_tasks(status);
CREATE INDEX idx_results_task ON analysis_results(task_id);
CREATE INDEX idx_results_severity ON analysis_results(severity);
CREATE INDEX idx_rules_category ON transformation_rules(category);
CREATE INDEX idx_audit_user ON audit_logs(user_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
```

---

## 6. API 设计

### 6.1 认证授权

| 方法 | 路径 | 描述 | 角色 |
|------|------|------|------|
| POST | `/api/auth/login` | 用户登录 | 公开 |
| POST | `/api/auth/logout` | 用户登出 | 所有 |
| GET | `/api/auth/me` | 获取当前用户信息 | 所有 |
| POST | `/api/auth/refresh` | 刷新 Token | 所有 |

### 6.2 项目管理

| 方法 | 路径 | 描述 | 角色 |
|------|------|------|------|
| GET | `/api/projects` | 获取项目列表（分页） | 所有 |
| POST | `/api/projects` | 创建项目（上传 Git/Jar/源码） | Analyst+ |
| GET | `/api/projects/{id}` | 获取项目详情 | 所有 |
| PUT | `/api/projects/{id}` | 更新项目 | Analyst+ |
| DELETE | `/api/projects/{id}` | 删除项目 | Analyst+ |

**分页参数**:
```
GET /api/projects?page=1&size=20&sort=createdAt,desc&status=COMPLETED
```

### 6.3 分析任务

| 方法 | 路径 | 描述 | 角色 |
|------|------|------|------|
| POST | `/api/projects/{id}/tasks` | 创建分析任务 | Analyst+ |
| GET | `/api/tasks/{id}` | 获取任务状态和进度 | 所有 |
| GET | `/api/tasks/{id}/results` | 获取分析结果详情（分页） | 所有 |
| POST | `/api/tasks/{id}/cancel` | 取消任务 | Analyst+ |
| GET | `/api/tasks/{id}/export` | 导出分析结果 | Analyst+ |

### 6.4 规则管理

| 方法 | 路径 | 描述 | 角色 |
|------|------|------|------|
| GET | `/api/rules` | 获取规则列表（分页） | 所有 |
| GET | `/api/rules/{id}` | 获取规则详情 | 所有 |
| PUT | `/api/rules/{id}` | 启用/禁用规则 | Admin |
| POST | `/api/rules` | 添加自定义规则 | Admin |
| PUT | `/api/rules/bulk` | 批量操作规则 | Admin |

### 6.5 报告

| 方法 | 路径 | 描述 | 角色 |
|------|------|------|------|
| POST | `/api/projects/{id}/reports` | 生成报告 | Analyst+ |
| GET | `/api/reports/{id}` | 获取报告信息 | 所有 |
| GET | `/api/reports/{id}/download` | 下载报告 | 所有 |

### 6.6 统一错误响应格式

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid input parameters",
    "details": [
      {
        "field": "git_url",
        "message": "Invalid URL format"
      }
    ],
    "timestamp": "2026-03-14T10:30:00Z",
    "request_id": "req_abc123"
  }
}
```

**错误码定义**:
- `VALIDATION_ERROR`: 参数验证失败
- `NOT_FOUND`: 资源不存在
- `UNAUTHORIZED`: 未认证
- `FORBIDDEN`: 无权限
- `INTERNAL_ERROR`: 服务器内部错误
- `TASK_FAILED`: 分析任务失败
- `PARSE_ERROR`: 代码解析失败

---

## 7. MVP 功能范围

### 7.1 MUST HAVE（核心功能）

| 模块 | 功能 | 优先级 | 周次 |
|------|------|--------|------|
| **认证安全** | Spring Security + JWT、RBAC、审计日志 | P0 | W1-2 |
| **项目管理** | Git 仓库上传、Jar 包上传、源码包 | P0 | W3 |
| **依赖分析** | Maven/Gradle 依赖扫描，Oracle/WebLogic 识别 | P0 | W4-5 |
| **代码扫描** | JavaParser AST 扫描（Oracle API、硬编码） | P0 | W6-9 |
| **SQL 分析** | Oracle 语法识别（ANTLR4） | P0 | W10-12 |
| **存储过程** | PL/SQL → 达梦/金仓转换（AST 基础转换） | P0 | W10-15 |
| **报告导出** | PDF 报告（含改造清单） | P0 | W16 |
| **Web 界面** | 项目列表、分析结果查看、基础图表 | P0 | W17-18 |
| **可视化** | ECharts 图表（依赖关系、问题分布） | P0 | W18 |

### 7.2 明确不支持（MVP 阶段标记为"需人工审核"）

| 功能 | MVP 处理 | 后续迭代 |
|------|----------|----------|
| **存储过程 - 包** | 标记需人工审核 | Phase 2 |
| **存储过程 - 复杂游标** | 标记需人工审核 | Phase 2 |
| **存储过程 - 动态 SQL** | 标记需人工审核 | Phase 2 |
| **存储过程 - 对象类型** | 标记需人工审核 | Phase 2 |
| **硬件 - 性能评估** | 基础规则检查 | Phase 2 |
| **规则配置** | YAML 配置文件 | Phase 2 (Web 界面) |
| **人天估算** | 简单规则估算 | Phase 3 (ML 模型) |

---

## 8. 开发计划

### 8.1 总体周期：19 周

| 阶段 | 周次 | 任务 | 交付物 | 里程碑 |
|------|------|------|--------|--------|
| **Phase 1** | W1-2 | 项目框架 + Spring Security | 可运行项目，JWT 登录，审计日志 | M1: 框架就绪 |
| **Phase 2** | W3 | 项目管理模块 | 可上传 Git/Jar/源码 | M2: 项目可创建 |
| **Phase 3** | W4-5 | 依赖分析引擎 | 输出依赖兼容性清单 | M3: 依赖分析完成 |
| **Phase 4** | W6-9 | JavaParser 代码扫描 | 输出 Java 代码问题清单 | M4: 代码扫描完成 |
| **Phase 5** | W10-12 | SQL 解析引擎（ANTLR4） | 可解析 Oracle SQL 语法 | M5: SQL 解析完成 |
| **Phase 6** | W13-15 | 存储过程转换引擎 | 输出转换后 PL/SQL | M6: 核心功能完成 |
| **Phase 7** | W16 | 报告导出模块 | PDF 报告生成 | M7: 报告可导出 |
| **Phase 8** | W17-18 | Web 前端 + 可视化 | 完整 Web 界面 | M8: 前端完成 |
| **Phase 9** | W19 | 集成测试 + Bug 修复 | MVP 就绪 | M9: MVP 发布 |

### 8.2 里程碑验收标准

| 里程碑 | 时间点 | 验收标准 |
|--------|--------|----------|
| **M1: 框架就绪** | W2 结束 | 可运行空项目，数据库连通，JWT 登录可用 |
| **M2: 项目可创建** | W3 结束 | 可上传 Git 仓库/Jar 包，文件存储正常 |
| **M3: 依赖分析完成** | W5 结束 | 可分析 pom.xml，输出 Oracle/WebLogic 依赖清单 |
| **M4: 代码扫描完成** | W9 结束 | JavaParser 扫描 Java 代码，识别 Oracle API 调用 |
| **M5: SQL 解析完成** | W12 结束 | ANTLR4 解析 Oracle SQL，识别 DECODE/CONNECT BY 等 |
| **M6: 核心功能完成** | W15 结束 | 可转换简单 PL/SQL 存储过程，输出转换后 SQL |
| **M7: 报告可导出** | W16 结束 | 可生成 PDF 报告，包含所有分析结果 |
| **M8: 前端完成** | W18 结束 | 完整 Web 界面，可查看结果、导出报告 |
| **M9: MVP 发布** | W19 结束 | 所有 P0 功能完成，集成测试通过 |

---

## 9. 性能指标

| 指标 | 目标值 | 说明 |
|------|--------|------|
| **单文件分析超时** | 30 秒 | 单个源文件最大分析时间 |
| **单任务超时** | 30 分钟 | 整个分析任务最大执行时间 |
| **最大并发任务** | 5 | 同时运行的分析任务上限 |
| **内存限制** | 4GB | 单任务最大内存使用 |
| **API 响应时间** | P95 < 500ms | 除分析任务外的 API |
| **文件上传大小** | 500MB | 单次上传最大限制 |

---

## 10. 测试策略

### 10.1 测试类型

| 类型 | 覆盖率要求 | 工具 |
|------|------------|------|
| **单元测试** | > 70% | JUnit 5 + Mockito |
| **集成测试** | 关键路径 100% | TestContainers |
| **E2E 测试** | 核心流程 | Playwright |
| **性能测试** | 关键 API | JMeter |

### 10.2 测试场景

**单元测试重点**:
- 规则引擎 AST 转换逻辑
- JavaParser 解析准确性
- 依赖分析准确性

**集成测试重点**:
- 项目上传 → 分析 → 报告 完整流程
- @Async 任务执行
- 数据库事务

**E2E 测试重点**:
- 用户登录 → 创建项目 → 查看报告
- 管理员配置规则

---

## 11. 风险与缓解

| 风险 | 影响 | 概率 | 缓解措施 |
|------|------|------|----------|
| **PL/SQL 解析复杂度高** | 高 | 高 | 使用 ANTLR4 成熟方案，优先覆盖基础语法，复杂情况标记人工审核 |
| **19 周周期紧张** | 高 | 中 | 严格控制 MVP 范围，每周评审进度，必要时裁剪 P1 功能 |
| **单人开发风险** | 高 | 高 | 优先保证核心功能（依赖 + 代码+SQL），存储过程分阶段实现 |
| **Java 版本检测不准确** | 中 | 中 | 提供手动配置选项，允许用户指定 Java 版本 |
| **银行安全合规** | 高 | 中 | 从设计阶段纳入认证、授权、审计，邀请安全团队早期介入 |
| **PDF 报告格式复杂** | 中 | 中 | 使用成熟模板引擎，先实现基础版，后续迭代优化 |

---

## 12. 部署架构

### 12.1 开发环境

```yaml
# docker-compose.dev.yml
version: '3.8'

services:
  backend:
    build: ./backend
    ports:
      - "8080:8080"
    volumes:
      - ./backend:/app
    environment:
      - SPRING_PROFILES_ACTIVE=dev
      - DATABASE_URL=postgresql://postgres:devpass@postgres:5432/xinchuang
    depends_on:
      - postgres
      - redis
      - minio
  
  frontend:
    build: ./frontend
    ports:
      - "5173:5173"
    volumes:
      - ./frontend:/app
  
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

### 12.2 生产环境（建议）

```
┌─────────────────────────────────────────────────────────────┐
│                    生产部署架构                              │
│                                                              │
│  ┌──────────────┐                                           │
│  │  Nginx       │                                           │
│  │  (反向代理)  │                                           │
│  └──────────────┘                                           │
│         │                                                   │
│    ┌────┴────┐                                              │
│    ▼         ▼                                               │
│  ┌──────┐ ┌──────┐                                          │
│  │前端  │ │后端  │                                          │
│  │静态  │ │Spring │                                          │
│  │文件  │ │Boot×3│                                          │
│  └──────┘ └──────┘                                          │
│              │                                               │
│         ┌────┴────┐                                          │
│         ▼         ▼                                           │
│  ┌──────────┐ ┌──────────┐                                   │
│  │ PostgreSQL│ │   Redis   │                                   │
│  │ 主从复制  │ │  Sentinel │                                   │
│  └──────────┘ └──────────┘                                   │
│                                                              │
│  ┌──────────┐ ┌──────────┐                                   │
│  │  MinIO    │ │  定时任务 │                                   │
│  │  集群     │ │  (Quartz) │                                   │
│  └──────────┘ └──────────┘                                   │
└─────────────────────────────────────────────────────────────┘
```

---

## 13. 后续迭代方向

### 13.1 Phase 2（MVP 之后，20-27 周）

| 功能 | 说明 |
|------|------|
| 规则 Web 配置界面 | 可视化配置转换规则 |
| 存储过程 - 包支持 | 支持 Oracle Package 解析转换 |
| 存储过程 - 复杂游标 | REF CURSOR、游标参数 |
| 存储过程 - 动态 SQL | EXECUTE IMMEDIATE 完整支持 |
| 硬件深度分析 | 性能评估、容量规划 |
| 更多数据库目标 | OceanBase、GaussDB、openGauss |

### 13.2 Phase 3（平台化，28-36 周）

| 功能 | 说明 |
|------|------|
| 机器学习辅助 | 基于历史改造案例学习转换模式 |
| 多租户支持 | SaaS 化部署能力 |
| API 开放平台 | 开放分析能力给第三方系统 |
| DevOps 集成 | 与 CI/CD 流水线集成 |
| 微服务拆分 | 分析引擎独立部署 |

---

## 14. 附录

### 14.1 Oracle → 达梦 常见转换规则

| Oracle 语法 | 达梦语法 | 备注 |
|-------------|----------|------|
| `NVL(a,b)` | `NVL(a,b)` 或 `COALESCE(a,b)` | 达梦兼容 NVL |
| `DECODE(a,b,c,d)` | `CASE WHEN a=b THEN c ELSE d END` | 需解析参数 |
| `CONNECT BY` | `WITH RECURSIVE` | 递归 CTE |
| `ROWNUM` | `ROWNUM` | 达梦兼容 |
| `SYSDATE` | `SYSDATE` | 达梦兼容 |
| `NUMBER` | `NUMBER` 或 `DECIMAL` | 达梦兼容 NUMBER |
| `VARCHAR2` | `VARCHAR` 或 `VARCHAR2` | 达梦兼容 VARCHAR2 |
| `TO_DATE()` | `TO_DATE()` | 达梦兼容 |
| `TRUNC()` | `TRUNC()` | 达梦兼容 |

### 14.2 ANTLR4 PL/SQL 语法文件来源

- GitHub: `/antlr/antlr4-plsql`
- 社区维护版本：`teocci/antlr4-plsql-grammar`
- 可根据需要自定义扩展

### 14.3 JavaParser 版本支持

| Java 版本 | JavaParser 支持 |
|-----------|----------------|
| Java 8 | ✅ JAVA_8 |
| Java 11 | ✅ JAVA_11 |
| Java 17 | ✅ JAVA_17 |
| Java 21 | ✅ JAVA_21 |
| Java 25 | ✅ JAVA_25 |

### 14.4 参考文档

- 达梦数据库兼容性文档
- 人大金仓迁移指南
- OceanBase 迁移工具文档
- ANTLR4 官方文档
- JavaParser 官方文档
- Spring Boot 官方文档
- SonarQube Java 分析最佳实践

---

## 修订历史

| 版本 | 日期 | 作者 | 变更说明 |
|------|------|------|----------|
| 1.0 | 2026-03-14 | Sisyphus | 初始版本（Java 技术栈，8 周周期） |
| 2.0 | 2026-03-14 | Sisyphus | 根据审查意见修订 v1：<br>- 技术栈改为 Python/FastAPI<br>- 周期延长至 16 周<br>- 添加完整安全设计 |
| 3.0 | 2026-03-14 | Sisyphus | **方案 C - 纯 Java 后端**：<br>- 后端：Python → Spring Boot 3.2 + Java 21<br>- 周期：16 周 → 19 周<br>- Java 解析：javalang → JavaParser 3.26+<br>- 彻底解决 Java 版本支持问题（Java 1-25）<br>- 无维护风险（JavaParser 活跃维护） |
