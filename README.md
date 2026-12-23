# AI 驱动的智能数据分析平台（NL2SQL + Agent）

> 用一句话查数据：自然语言提问 → 自动生成 SQL → 安全校验 → 执行出结果，全程流式可视。

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-brightgreen)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-1.25.0-blue)](https://docs.langchain4j.dev)
[![Java](https://img.shields.io/badge/Java-17%2B-orange)](https://openjdk.org)
[![License](https://img.shields.io/badge/License-MIT-lightgrey)](LICENSE)

**一分钟体验**：`mvn spring-boot:run` 后打开 http://localhost:8080 ，输入「每个城市的订单销售额是多少」，
即可看到五阶段流水线实时推送、生成的 SQL 与结果表格。**无需任何 API Key**（自动降级规则生成器），
配上大模型 Key 后即切换为 LangChain4j 大模型生成。

![架构图](docs/architecture.svg)

## 核心亮点

- **RAG 全链路**：业务术语 / 表结构 / 历史问答对向量化入知识库，混合检索（向量余弦 + 术语命中加权 Rerank）
  召回后做 **Schema 裁剪**，只把相关表注入 Prompt，治理幻觉字段、控制 Token 成本。
- **结构化输出**：模型输出 `{sql, reason}` JSON，生成与执行分离，选表理由可观测、可复核。
- **SQL 安全护栏**：只放行单条 SELECT，拦截 DDL/DML、多语句、注释注入、白名单外表，强制 LIMIT 上限，
  防 Prompt 注入诱导越权查询与全表扫描。
- **反思重试**：执行报错回喂生成器修正后重试，超限才报错，不把错误直接抛给用户。
- **多数据源路由**：`AbstractRoutingDataSource` + ThreadLocal 上下文按租户路由，防串库；
  内置 H2 演示库，MySQL/PostgreSQL 配置占位即插即用。
- **工程化**：SSE 分阶段推送、耗时/Token 统计、统一返回体、参数校验、全局异常处理、
  有界线程池；代码遵循《阿里巴巴 Java 开发手册》（分层、命名、常量、Javadoc、日志规范）。

## 快速启动

```bash
# 方式一：Maven（JDK 17+）
mvn spring-boot:run

# 方式二：Docker
docker compose up --build
```

接入大模型（可选，OpenAI 兼容接口）：

```bash
export LLM_API_KEY=sk-xxx
export LLM_BASE_URL=https://api.openai.com/v1   # 可换 DeepSeek / 通义等兼容接口
export LLM_MODEL=gpt-4o-mini
mvn spring-boot:run
```

接口示例：

```bash
# SSE 流式（五阶段事件）
curl -N -X POST localhost:8080/api/ask -H 'Content-Type: application/json' \
  -d '{"question":"每个城市的订单销售额是多少"}'
# 同步版 / 表结构 / 健康检查
curl -X POST localhost:8080/api/ask/sync -H 'Content-Type: application/json' -d '{"question":"按状态统计订单"}'
curl localhost:8080/api/schema
curl localhost:8080/api/health
```

## 技术栈（2026-12 核实最新版）

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| Java | 17（兼容 21/25） | 语言基线 |
| Spring Boot | 4.2.1 | Web / SSE / 校验 / JDBC |
| LangChain4j | 1.25.0 | ChatModel 大模型接入（OpenAI 兼容） |
| H2 | Boot 管理版本 | 演示库（MySQL 模式） |
| JUnit 5 | Boot 管理版本 | 护栏 / 召回 / 流水线测试 |

## 项目结构

```
src/main/java/com/dong/nl2sql
├── controller/   接口层：SSE 提问、同步提问、全局异常处理
├── service/      业务层：五阶段流水线编排、反思重试、耗时/Token 统计
├── rag/          知识库、TF-IDF 向量化（可换真实 Embedding）、向量库、召回+Rerank
├── schema/       表结构注册表与白名单
├── llm/          Prompt 构造、大模型生成器、规则兜底生成器
├── guard/        SQL 安全护栏
├── dao/          多数据源路由、只读查询、演示数据初始化
├── dto/ vo/      请求 DTO（参数校验）/ 阶段事件 VO
└── common/       统一返回体、业务异常、错误码
```

## 设计说明

- **为什么 Schema 裁剪**：全库表结构塞进 Prompt 既费 Token 又诱发幻觉字段；
  先 RAG 召回相关表再注入，生成 SQL 的选表准确率与可控性都更好。
- **为什么生成与执行分离**：模型输出不可信，必须过护栏（只读、白名单、LIMIT）才能执行，
  这是 NL2SQL 上生产的前提。
- **为什么保留规则生成器**：无 Key / 模型故障时系统仍可演示与降级，测试也不依赖外部服务。
- **可替换点**：`EmbeddingService` 可换 LangChain4j EmbeddingModel；`VectorStore` 可换 pgvector/Milvus；
  数据源在 `AppConfig` 按租户注册 MySQL/PostgreSQL。

## 测试

```bash
mvn test   # 安全护栏 / RAG 召回 / 全流水线集成测试
```

## 作者

董嘉良 · 南昌航空大学科技学院软件工程 2027 届 · Java 后端 / AI 应用开发
