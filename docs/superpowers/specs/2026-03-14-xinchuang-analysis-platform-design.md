# 信创改造分析平台设计文档

**版本**: 1.0  
**日期**: 2026-03-14  
**状态**: Draft  
**作者**: Sisyphus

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
- 1-2 个月 MVP 周期，专注业务逻辑
- 设计良好的单体日后可以拆分为微服务

### 3.2 技术架构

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
│              后端 (Spring Boot 3 + Java 17)                      │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │  API Layer (REST Controller)                             │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Core Services (项目管理、任务调度、报告生成)              │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Analysis Engine (分析引擎 - 核心)                        │  │
│  │  - 依赖分析 Analyzer                                      │  │
│  │  - 代码扫描 Scanner                                       │  │
│  │  - 数据库分析 Analyzer + 存储过程转换引擎                   │  │
│  ├──────────────────────────────────────────────────────────┤  │
│  │  Rule Engine (规则引擎)                                   │  │
│  │  - 预置规则库 (YAML/JSON)                                 │  │
│  │  - 规则配置 Manager                                       │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        ▼                     ▼                     ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  PostgreSQL   │    │   MinIO       │    │  Redis        │
│  元数据存储    │    │   文件存储    │    │  任务缓存     │
└───────────────┘    └───────────────┘    └───────────────┘
```

### 3.3 技术栈选型

| 层次 | 技术选型 | 理由 |
|------|----------|------|
| **前端** | Vue3 + TypeScript + Element Plus | 开发效率高，组件丰富 |
| **可视化** | ECharts | 成熟的图表库，支持复杂关系图 |
| **后端** | Spring Boot 3 + Java 17 | 银行主流技术栈，生态成熟 |
| **SQL 解析** | JSqlParser + 自研 PL/SQL 解析器 | Java 生态最好的 SQL 解析库 |
| **代码扫描** | JavaParser + 自研规则引擎 | AST 级代码分析 |
| **依赖分析** | Maven Model + 自研规则 | 原生支持 POM 解析 |
| **报告导出** | Apache PDFBox | 成熟的 PDF 生成库 |
| **数据库** | PostgreSQL | 开源，功能强大 |
| **文件存储** | MinIO | S3 兼容，部署简单 |
| **缓存** | Redis | 任务状态缓存 |

---

## 4. 核心模块设计

### 4.1 存储过程转换引擎

这是平台的核心功能，需要重点设计。

#### 4.1.1 引擎架构

```
┌─────────────────────────────────────────────────────────────┐
│                    存储过程转换引擎                          │
│                                                              │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐       │
│  │ 词法解析器  │ → │ 语法解析器  │ → │ AST 构建器   │       │
│  │ (Lexer)     │   │ (Parser)    │   │             │       │
│  └─────────────┘   └─────────────┘   └─────────────┘       │
│                                              │                │
│                                              ▼               │
│  ┌─────────────┐   ┌─────────────┐   ┌─────────────┐       │
│  │ 目标 SQL    │ ← │ 代码生成器  │ ← │ 规则转换器  │       │
│  │ (达梦/金仓)  │   │ (Generator) │   │ (Transformer) │       │
│  └─────────────┘   └─────────────┘   └─────────────┘       │
│                                              ▲                │
│                                              │               │
│                               ┌──────────────────────────┐  │
│                               │   转换规则库 (YAML)       │  │
│                               │   - CONNECT BY → CTE     │  │
│                               │   - DECODE → CASE WHEN   │  │
│                               │   - NVL → COALESCE       │  │
│                               │   - 自定义函数映射        │  │
│                               └──────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

#### 4.1.2 转换规则分类

| 规则类别 | 示例 | 复杂度 |
|----------|------|--------|
| **语法级转换** | DECODE → CASE WHEN | 低 |
| **函数映射** | NVL → COALESCE | 低 |
| **查询改写** | CONNECT BY → CTE 递归 | 中 |
| **数据类型** | NUMBER → DECIMAL | 低 |
| **包/过程** | DBMS_OUTPUT → 自定义 | 高 |
| **游标** | REF CURSOR → 结果集 | 高 |
| **动态 SQL** | EXECUTE IMMEDIATE | 高 |

#### 4.1.3 转换策略

1. **第一阶段**（MVP）: 基于规则的转换，覆盖 80% 常见语法
2. **第二阶段**: 复杂逻辑标记为"需人工审核"
3. **输出**: 转换后的 SQL + 修改建议列表 + 无法自动转换的告警

### 4.2 依赖分析引擎

```
输入：pom.xml / build.gradle / jar 文件
  │
  ▼
┌─────────────────┐
│  依赖解析器     │
│  - Maven Parser │
│  - Gradle Parser│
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

### 4.3 代码扫描引擎

```
输入：Java 源代码
  │
  ▼
┌─────────────────┐
│  AST 解析器      │
│  (JavaParser)   │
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

### 4.4 规则引擎设计

规则以 YAML 格式存储，支持热加载：

```yaml
# rules/sql/oracle-functions.yml
category: SQL_FUNCTION
enabled: true
rules:
  - name: NVL_TO_COALESCE
    description: "Oracle NVL 函数转换为标准 COALESCE"
    source_pattern: "NVL\\(\\s*(.+?)\\s*,\\s*(.+?)\\s*\\)"
    target_pattern: "COALESCE($1, $2)"
    target_databases: [DAMENG, KINGBASE, OCEANBASE]
    severity: LOW
    
  - name: DECODE_TO_CASE
    description: "Oracle DECODE 转换为 CASE WHEN"
    source_pattern: "DECODE\\((.+)\\)"
    target_pattern: "CASE $1 END"  # 需要更复杂的解析
    target_databases: [DAMENG, KINGBASE, OCEANBASE]
    severity: MEDIUM
```

---

## 5. 数据库设计

### 5.1 核心表结构

```sql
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
    source_pattern TEXT,
    target_pattern TEXT,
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
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建索引
CREATE INDEX idx_tasks_project ON analysis_tasks(project_id);
CREATE INDEX idx_results_task ON analysis_results(task_id);
CREATE INDEX idx_results_severity ON analysis_results(severity);
CREATE INDEX idx_rules_category ON transformation_rules(category);
```

---

## 6. API 设计

### 6.1 项目管理

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | `/api/projects` | 创建项目（上传 Git/Jar/源码） |
| GET | `/api/projects` | 获取项目列表 |
| GET | `/api/projects/{id}` | 获取项目详情 |
| DELETE | `/api/projects/{id}` | 删除项目 |

### 6.2 分析任务

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | `/api/projects/{id}/tasks` | 创建分析任务 |
| GET | `/api/tasks/{id}` | 获取任务状态和进度 |
| GET | `/api/tasks/{id}/results` | 获取分析结果详情 |
| POST | `/api/tasks/{id}/cancel` | 取消任务 |

### 6.3 规则管理

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | `/api/rules` | 获取规则列表 |
| PUT | `/api/rules/{id}` | 启用/禁用规则 |
| POST | `/api/rules` | 添加自定义规则 |

### 6.4 报告

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | `/api/projects/{id}/reports` | 生成报告 |
| GET | `/api/reports/{id}/download` | 下载报告 |

---

## 7. MVP 功能范围

### 7.1 MUST HAVE（核心功能）

| 模块 | 功能 | 优先级 |
|------|------|--------|
| **项目管理** | Git 仓库上传、Jar 包上传 | P0 |
| **依赖分析** | Maven/Gradle 依赖扫描，Oracle/WebLogic 识别 | P0 |
| **代码扫描** | Java 基础扫描（Oracle API、硬编码） | P0 |
| **SQL 分析** | Oracle 语法识别（CONNECT BY、DECODE、NVL 等） | P0 |
| **存储过程** | PL/SQL → 达梦/金仓转换（覆盖 80% 常见语法） | P0 |
| **报告导出** | PDF 报告（含改造清单） | P0 |
| **Web 界面** | 项目列表、分析结果查看、基础图表 | P0 |

### 7.2 简化处理（MVP 阶段）

| 功能 | MVP 处理 | 后续迭代 |
|------|----------|----------|
| **规则配置** | YAML 配置文件 | Web 配置界面 |
| **存储过程** | 复杂游标需人工审核 | 自动转换 |
| **硬件分析** | 基础规则检查 | 深度性能评估 |
| **人天估算** | 简单规则估算 | 机器学习模型 |
| **可视化** | 基础 ECharts 图表 | 交互式关系图 |

---

## 8. 开发计划

### 8.1 总体周期：8 周

| 阶段 | 周次 | 任务 | 交付物 |
|------|------|------|--------|
| **Phase 1** | W1-2 | 项目框架 + 依赖分析引擎 | 可上传项目、输出依赖清单 |
| **Phase 2** | W3-4 | SQL 解析引擎 + 存储过程转换 | 可解析 PL/SQL、输出转换后 SQL |
| **Phase 3** | W5 | 代码扫描引擎 | 输出 Java 代码问题清单 |
| **Phase 4** | W6 | Web 前端 + 结果展示 | 可查看分析结果 |
| **Phase 5** | W7 | 报告导出 + 可视化图表 | PDF 报告、ECharts 图 |
| **Phase 6** | W8 | 集成测试 + Bug 修复 | MVP 就绪 |

### 8.2 里程碑

| 里程碑 | 时间点 | 验收标准 |
|--------|--------|----------|
| **M1: 框架就绪** | W2 结束 | 可运行空项目，数据库连通 |
| **M2: 核心引擎** | W4 结束 | 可分析示例 PL/SQL 并输出转换结果 |
| **M3: 前端可用** | W6 结束 | 完整流程可走通 |
| **M4: MVP 发布** | W8 结束 | 所有 P0 功能完成 |

---

## 9. 风险与缓解

| 风险 | 影响 | 概率 | 缓解措施 |
|------|------|------|----------|
| **存储过程解析复杂度高** | 高 | 高 | 优先覆盖常见语法，复杂情况标记人工审核 |
| **单人开发周期风险** | 高 | 中 | 严格控制 MVP 范围，砍掉非必要功能 |
| **规则库不完善** | 中 | 高 | 预置基础规则 + 可配置扩展机制 |
| **PDF 报告格式复杂** | 中 | 中 | 使用成熟模板引擎，先实现基础版 |

---

## 10. 后续迭代方向

### 10.1 Phase 2（MVP 之后）

- 规则 Web 配置界面
- 更多数据库目标支持（OceanBase、GaussDB）
- 存储过程复杂语法支持（包、游标）
- 微服务拆分（分析引擎独立部署）

### 10.2 Phase 3（平台化）

- 机器学习辅助改造建议
- 多租户支持
- API 开放平台
- 与 DevOps 工具链集成

---

## 11. 附录

### 11.1 Oracle → 达梦 常见转换规则

| Oracle 语法 | 达梦语法 | 备注 |
|-------------|----------|------|
| `NVL(a,b)` | `COALESCE(a,b)` 或 `NVL(a,b)` | 达梦兼容 NVL |
| `DECODE(a,b,c,d)` | `CASE WHEN a=b THEN c ELSE d END` | 需解析参数 |
| `CONNECT BY` | `WITH RECURSIVE` | 递归 CTE |
| `ROWNUM` | `ROWNUM` | 达梦兼容 |
| `SYSDATE` | `SYSDATE` | 达梦兼容 |
| `NUMBER` | `DECIMAL` / `NUMBER` | 达梦兼容 NUMBER |
| `VARCHAR2` | `VARCHAR` | 达梦兼容 VARCHAR2 |

### 11.2 参考文档

- 达梦数据库兼容性文档
- 人大金仓迁移指南
- OceanBase 迁移工具文档
- JSqlParser 官方文档
- JavaParser 官方文档

---

## 修订历史

| 版本 | 日期 | 作者 | 变更说明 |
|------|------|------|----------|
| 1.0 | 2026-03-14 | Sisyphus | 初始版本 |
