# AI-Friendly 架构设计文档

**版本**: 3.1  
**日期**: 2026-03-14  
**变更**: 在方案 C 基础上预留 AI 扩展接口

---

## 一、设计原则

### 核心原则

| 原则 | 说明 | 实现方式 |
|------|------|----------|
| **渐进式** | MVP 不用 AI，但预留接口 | 接口先行，实现后置 |
| **可插拔** | AI 能力可选启用 | Profile 控制 |
| **国产优先** | 支持国产大模型 | Spring AI + 智谱/通义 |
| **数据隔离** | 敏感数据不传外部 | 本地 Embedding + 私有部署 |
| **成本可控** | LLM 调用按需启用 | Feature Flag |

---

## 二、架构设计

### 2.1 分层架构（AI-Friendly）

```
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot 应用                          │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  API Layer (REST Controller)                        │   │
│  │  - /api/projects (项目管理)                         │   │
│  │  - /api/analysis (分析任务)                         │   │
│  │  - /api/ai/** (AI 增强功能) ← 预留                  │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  Core Services (核心业务)                           │   │
│  │  - DependencyAnalyzer (依赖分析)                     │   │
│  │  - CodeScanner (代码扫描)                           │   │
│  │  - SqlTransformer (SQL 转换)                         │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  AI Services (AI 增强) ← 预留                       │   │
│  │  - AiCodeAssistant (代码助手) - Interface           │   │
│  │  - AiSuggestionGenerator (建议生成) - Interface     │   │
│  │  - HistoricalCaseSearch (案例搜索) - Interface      │   │
│  │                                                     │   │
│  │  实现：                                              │   │
│  │  - MockAiService (MVP 默认，返回空/固定值)           │   │
│  │  - SpringAiService (Phase 3, 真实 AI 实现)          │   │
│  └─────────────────────────────────────────────────────┘   │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  Data Layer                                         │   │
│  │  - PostgreSQL (结构化数据)                          │   │
│  │  - Vector Store (向量数据) ← 预留                   │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

---

## 三、数据库设计（AI 扩展）

### 3.1 新增表结构

```sql
-- AI 生成的建议（预留）
CREATE TABLE ai_suggestions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    analysis_result_id UUID REFERENCES analysis_results(id),
    suggestion_type VARCHAR(50),  -- REFACTORING/EXPLANATION/ALTERNATIVE
    ai_model VARCHAR(100),        -- 使用的 AI 模型
    content TEXT,
    confidence_score DECIMAL(5,4), -- 置信度 0-1
    tokens_used INTEGER,
    cost_cents DECIMAL(10,4),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    -- 索引
    INDEX idx_suggestions_result (analysis_result_id),
    INDEX idx_suggestions_type (suggestion_type)
);

-- 历史改造案例库（用于 RAG）
CREATE TABLE historical_cases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_title VARCHAR(255),
    case_description TEXT,
    original_code TEXT,
    transformed_code TEXT,
    tags TEXT[],  -- 标签数组
    embedding VECTOR(1536),  -- 向量嵌入（OpenAI/智谱）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    
    -- 索引
    INDEX idx_cases_tags USING GIN (tags),
    INDEX idx_cases_embedding USING HNSW (embedding vector_cosine_ops)
);

-- AI 调用审计（成本追踪）
CREATE TABLE ai_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    action VARCHAR(100),  -- GENERATE_SUGGESTION/SEARCH_CASES/EXPLAIN_CODE
    model VARCHAR(100),
    prompt_tokens INTEGER,
    completion_tokens INTEGER,
    total_tokens INTEGER,
    cost_cents DECIMAL(10,4),
    latency_ms INTEGER,
    request_payload JSONB,
    response_payload JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    -- 索引
    INDEX idx_ai_audit_user (user_id),
    INDEX idx_ai_audit_action (action),
    INDEX idx_ai_audit_created (created_at)
);

-- Feature Flag 配置
CREATE TABLE feature_flags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    flag_key VARCHAR(100) UNIQUE NOT NULL,
    flag_value BOOLEAN DEFAULT false,
    description TEXT,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 初始化 AI 相关 Feature Flag
INSERT INTO feature_flags (flag_key, flag_value, description) VALUES
('ai.enabled', false, '是否启用 AI 功能'),
('ai.suggestion.enabled', false, '是否启用 AI 生成改造建议'),
('ai.search.enabled', false, '是否启用 AI 案例搜索'),
('ai.explanation.enabled', false, '是否启用 AI 代码解释'),
('ai.provider', 'mock', 'AI Provider: mock/zhipuai/tongyi'),
('ai.model', 'mock', '使用的模型名称');
```

---

## 四、服务层设计（接口先行）

### 4.1 AI 服务接口定义

```java
package com.xinchuang.service.ai;

/**
 * AI 代码助手接口
 * 
 * MVP 阶段：MockAiServiceImpl（返回空/固定值）
 * Phase 3: SpringAiServiceImpl（真实 AI 实现）
 */
public interface AiCodeAssistant {
    
    /**
     * 生成代码改造建议
     */
    AiSuggestion generateRefactoringSuggestion(CodeIssue issue);
    
    /**
     * 解释复杂代码
     */
    String explainCode(String code, String language);
    
    /**
     * 生成转换规则
     */
    List<TransformationRule> generateTransformationRules(
        String originalPattern, 
        String targetPattern
    );
    
    /**
     * 判断是否可用
     */
    default boolean isAvailable() {
        return false; // MVP 默认不可用
    }
}
```

```java
package com.xinchuang.service.ai;

/**
 * AI 改造建议生成器
 */
public interface AiSuggestionGenerator {
    
    /**
     * 为分析结果生成 AI 增强建议
     */
    List<AiSuggestion> generateSuggestions(List<AnalysisResult> results);
    
    /**
     * 生成个性化改造方案
     */
    RefactoringPlan generateRefactoringPlan(Project project);
    
    /**
     * 判断是否可用
     */
    default boolean isAvailable() {
        return false;
    }
}
```

```java
package com.xinchuang.service.ai;

/**
 * 历史案例搜索（RAG）
 */
public interface HistoricalCaseSearch {
    
    /**
     * 语义搜索相似案例
     */
    List<HistoricalCase> searchSimilarCases(String query, int limit);
    
    /**
     * 搜索与问题相似的案例
     */
    List<HistoricalCase> searchSimilarCases(CodeIssue issue, int limit);
    
    /**
     * 添加案例到知识库
     */
    void addCaseToKnowledgeBase(HistoricalCase case);
    
    /**
     * 判断是否可用
     */
    default boolean isAvailable() {
        return false;
    }
}
```

---

### 4.2 MVP 阶段：Mock 实现

```java
package com.xinchuang.service.ai;

import com.xinchuang.model.AnalysisResult;
import com.xinchuang.model.AiSuggestion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Mock AI 服务实现
 * 
 * MVP 阶段默认实现，不依赖外部 AI 服务
 */
@Service
@Profile("!ai-enabled")  // 非 ai-enabled profile 时启用
@Slf4j
public class MockAiCodeAssistant implements AiCodeAssistant {
    
    @Override
    public AiSuggestion generateRefactoringSuggestion(CodeIssue issue) {
        log.debug("Mock AI: Skipping suggestion generation for issue: {}", 
            issue.getIssueType());
        
        // 返回空建议，不阻断流程
        return AiSuggestion.builder()
            .issueId(issue.getId())
            .suggestion("AI 建议功能暂未启用")
            .confidenceScore(0.0)
            .aiModel("mock")
            .build();
    }
    
    @Override
    public String explainCode(String code, String language) {
        log.debug("Mock AI: Skipping code explanation");
        return "AI 代码解释功能暂未启用";
    }
    
    @Override
    public List<TransformationRule> generateTransformationRules(
            String originalPattern, String targetPattern) {
        log.debug("Mock AI: Skipping rule generation");
        return List.of();
    }
    
    @Override
    public boolean isAvailable() {
        return false;
    }
}
```

---

### 4.3 Phase 3：Spring AI 实现（预留）

```java
package com.xinchuang.service.ai;

import com.xinchuang.model.AnalysisResult;
import com.xinchuang.model.AiSuggestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Spring AI 实现
 * 
 * Phase 3 启用，需要配置 AI Provider
 */
@Service
@Profile("ai-enabled")
@RequiredArgsConstructor
@Slf4j
public class SpringAiCodeAssistant implements AiCodeAssistant {
    
    private final ChatClient chatClient;
    private final EmbeddingModel embeddingModel;
    
    @Override
    public AiSuggestion generateRefactoringSuggestion(CodeIssue issue) {
        log.info("Generating AI suggestion for issue: {}", issue.getIssueType());
        
        String prompt = buildSuggestionPrompt(issue);
        
        String response = chatClient.prompt()
            .system("你是一位信创改造专家，熟悉 Oracle 到国产数据库的迁移")
            .user(prompt)
            .call()
            .content();
        
        return AiSuggestion.builder()
            .issueId(issue.getId())
            .suggestion(response)
            .confidenceScore(0.85)  // TODO: 从 AI 获取
            .aiModel("zhipuai/glm-4")
            .build();
    }
    
    @Override
    public String explainCode(String code, String language) {
        return chatClient.prompt()
            .system("请用简洁的中文解释这段代码的功能")
            .user("代码语言：" + language + "\n代码:\n" + code)
            .call()
            .content();
    }
    
    private String buildSuggestionPrompt(CodeIssue issue) {
        return String.format("""
            请为以下代码问题提供改造建议：
            
            问题类型：%s
            严重程度：%s
            原始代码:
            %s
            
            目标数据库：%s
            
            请提供：
            1. 问题说明
            2. 改造建议
            3. 示例代码
            """,
            issue.getIssueType(),
            issue.getSeverity(),
            issue.getOriginalCode(),
            "达梦"
        );
    }
    
    @Override
    public boolean isAvailable() {
        return true;
    }
}
```

---

## 五、API 设计（预留 AI 端点）

### 5.1 AI 相关 API

```java
package com.xinchuang.api.v1;

import com.xinchuang.service.ai.AiCodeAssistant;
import com.xinchuang.service.ai.AiSuggestionGenerator;
import com.xinchuang.service.dto.AiSuggestionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    
    private final AiCodeAssistant aiCodeAssistant;
    private final AiSuggestionGenerator aiSuggestionGenerator;
    
    /**
     * 生成改造建议
     */
    @PostMapping("/suggestions/{resultId}")
    public ResponseEntity<AiSuggestionResponse> generateSuggestion(
            @PathVariable UUID resultId) {
        
        if (!aiCodeAssistant.isAvailable()) {
            return ResponseEntity.status(503)
                .body(AiSuggestionResponse.error("AI 功能暂未启用"));
        }
        
        // 生成建议
        // ...
        return ResponseEntity.ok(result);
    }
    
    /**
     * 解释代码
     */
    @PostMapping("/explain")
    public ResponseEntity<String> explainCode(
            @RequestBody CodeExplanationRequest request) {
        
        if (!aiCodeAssistant.isAvailable()) {
            return ResponseEntity.status(503).body("AI 功能暂未启用");
        }
        
        String explanation = aiCodeAssistant.explainCode(
            request.getCode(), 
            request.getLanguage()
        );
        
        return ResponseEntity.ok(explanation);
    }
    
    /**
     * 搜索相似案例（RAG）
     */
    @GetMapping("/cases/search")
    public ResponseEntity<List<HistoricalCase>> searchCases(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int limit) {
        
        // 调用 HistoricalCaseSearch 服务
        // ...
        return ResponseEntity.ok(cases);
    }
    
    /**
     * 获取 AI 功能状态
     */
    @GetMapping("/status")
    public ResponseEntity<AiStatusResponse> getAiStatus() {
        return ResponseEntity.ok(AiStatusResponse.builder()
            .enabled(aiCodeAssistant.isAvailable())
            .provider("mock")  // 或 "zhipuai", "tongyi"
            .features(List.of(
                AiFeature.builder().name("suggestion").enabled(false).build(),
                AiFeature.builder().name("explanation").enabled(false).build(),
                AiFeature.builder().name("search").enabled(false).build()
            ))
            .build());
    }
}
```

---

## 六、配置设计

### 6.1 application.yml（预留 AI 配置）

```yaml
# application.yml
spring:
  application:
    name: xinchuang-analysis-platform
  
  # AI 配置（Phase 3 启用）
  ai:
    enabled: false  # MVP 阶段关闭
    
    # Provider 选择
    provider: mock  # mock | zhipuai | tongyi | openai
    
    # 智谱 AI 配置
    zhipuai:
      api-key: ${ZHIPUAI_API_KEY:}
      base-url: https://open.bigmodel.cn/api/paas/v4
      chat-model: glm-4
      embedding-model: embedding-2
      temperature: 0.7
    
    # 通义千问配置
    tongyi:
      api-key: ${TONGYI_API_KEY:}
      base-url: https://dashscope.aliyuncs.com/api/v1
      chat-model: qwen-max
      embedding-model: text-embedding-v2
    
    # 成本限制
    cost-limit:
      daily-budget-cents: 1000  # 每日预算 $10
      max-tokens-per-request: 4096
    
    # Feature Flag
    features:
      suggestion:
        enabled: false
        min-severity: MEDIUM  # 仅中等问题以上生成 AI 建议
      explanation:
        enabled: false
      search:
        enabled: false
        min-similarity: 0.75

# 日志配置
logging:
  level:
    com.xinchuang.service.ai: DEBUG
    org.springframework.ai: INFO
```

---

## 七、Maven 依赖（可选）

```xml
<project>
    <dependencies>
        <!-- 核心依赖（MVP） -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        
        <!-- AI 依赖（Phase 3 可选） -->
        <!-- 
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-zhipuai-spring-boot-starter</artifactId>
            <version>1.0.0-M4</version>
            <scope>provided</scope>  ← provided 表示可选
        </dependency>
        
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-pgvector-store</artifactId>
            <version>1.0.0-M4</version>
            <scope>provided</scope>
        </dependency>
        -->
    </dependencies>
    
    <profiles>
        <!-- AI 启用 Profile -->
        <profile>
            <id>ai-enabled</id>
            <dependencies>
                <dependency>
                    <groupId>org.springframework.ai</groupId>
                    <artifactId>spring-ai-zhipuai-spring-boot-starter</artifactId>
                </dependency>
            </dependencies>
        </profile>
    </profiles>
</project>
```

---

## 八、实施路线图

| 阶段 | 周次 | AI 能力 | 状态 |
|------|------|--------|------|
| **MVP** | W1-19 | 预留接口，Mock 实现 | ✅ 本设计 |
| **Phase 3** | W20-24 | AI 改造建议生成 | ⏳ 规划中 |
| **Phase 3** | W25-28 | RAG 案例搜索 | ⏳ 规划中 |
| **Phase 3** | W29-32 | AI 代码解释 | ⏳ 规划中 |

---

## 九、启用 AI 的步骤

### MVP 阶段（现在）

1. ✅ 接口定义完成
2. ✅ Mock 实现完成
3. ✅ 数据库表预留
4. ✅ API 端点预留
5. ✅ Feature Flag 控制

### Phase 3 启用 AI

```bash
# 1. 获取 API Key（智谱 AI）
export ZHIPUAI_API_KEY=your-api-key-here

# 2. 启用 AI Profile
mvn spring-boot:run -Pai-enabled

# 3. 或在 application.yml 中启用
spring:
  ai:
    enabled: true
    provider: zhipuai
```

---

## 十、成本估算

| 功能 | Token/次 | 单价（$） | 1000 次成本 |
|------|---------|----------|------------|
| **AI 建议生成** | 500 | $0.005/1K | $2.5 |
| **代码解释** | 300 | $0.005/1K | $1.5 |
| **案例搜索** | 200 | $0.001/1K | $0.2 |
| **总计/1000 次** | - | - | **$4.2** |

**建议**: MVP 阶段不启用 AI，Phase 3 按需启用，设置每日预算上限。

---

## 修订历史

| 版本 | 日期 | 作者 | 变更说明 |
|------|------|------|----------|
| 3.0 | 2026-03-14 | Sisyphus | 方案 C - 纯 Java 后端 |
| **3.1** | **2026-03-14** | **Sisyphus** | **AI-Friendly 架构设计** |
