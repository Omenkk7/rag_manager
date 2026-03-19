# 个人知识库 RAG 文档切片与索引管理系统

## 项目简介

这是一个基于 `JavaFX + JDBC + MySQL` 的桌面端 RAG 后台管理系统，用于模拟个人知识库场景下的文档切片、索引状态管理、检索日志记录和统计分析流程。

当前版本已覆盖以下核心能力：

- 用户与角色管理
- 文档管理
- 切片策略管理
- 切片结果查询
- 文档级 / 切片级索引状态管理
- 检索日志记录
- 知识库分组管理
- 统计报表

## 技术栈

- Java 17
- JavaFX
- Maven
- MySQL 8
- JDBC

## 功能模块

系统包含 8 个主要页签：

1. 用户管理
2. 文档管理
3. 切片策略
4. 切片结果
5. 索引管理
6. 检索日志
7. 知识库分组
8. 统计报表

## 切片设计

切片逻辑已采用策略模式实现。

当前支持的切片策略：

- `FIXED`：固定长度切片
- `PARAGRAPH`：按段落切片
- `SEMANTIC`：规则近似版语义切片

关键类：

- [StrategyBasedChunkingEngine.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/StrategyBasedChunkingEngine.java)
- [ChunkStrategyHandler.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/ChunkStrategyHandler.java)
- [FixedLengthChunkStrategy.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/FixedLengthChunkStrategy.java)
- [ParagraphChunkStrategy.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/ParagraphChunkStrategy.java)
- [SemanticChunkStrategy.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/SemanticChunkStrategy.java)

## 数据库说明

核心表：

- `Users`
- `Documents`
- `ChunkStrategies`
- `DocumentChunks`
- `IndexStatus`
- `SearchLogs`
- `KnowledgeBases`
- `KBDocRelation`

其中 `IndexStatus` 已支持：

- 文档级索引状态
- 切片级索引状态

SQL 文件：

- [schema.sql](/g:/agent/rag-base/src/main/resources/db/schema.sql)
- [sample_data.sql](/g:/agent/rag-base/src/main/resources/db/sample_data.sql)

## 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8.x

默认数据库配置见：

- [application.properties](/g:/agent/rag-base/src/main/resources/application.properties)

默认库信息：

- 地址：`127.0.0.1:3306`
- 库名：`rag_base`

## 启动流程

### 1. 准备数据库

先确保本地 MySQL 已启动。

### 2. 初始化或重建数据库

由于当前版本升级了 `IndexStatus` 表结构，建议首次运行前重建一次数据库。

执行顺序：

1. 执行 [schema.sql](/g:/agent/rag-base/src/main/resources/db/schema.sql)
2. 执行 [sample_data.sql](/g:/agent/rag-base/src/main/resources/db/sample_data.sql)

### 3. 修改数据库连接

如果你的数据库账号密码不是默认值，请修改：

- `db.url`
- `db.username`
- `db.password`

对应文件：

- [application.properties](/g:/agent/rag-base/src/main/resources/application.properties)

### 4. 启动项目

使用 Maven 启动：

```bash
mvn clean package
mvn javafx:run
```

或者在 IntelliJ IDEA 中直接运行：

1. 以 Maven 项目方式导入工程
2. 将项目 SDK 设置为 `Java 17`
3. 运行主类 `cn.hollis.llm.ragbase.Launcher`

启动入口：

- [Launcher.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/Launcher.java)
- [RagBaseApplication.java](/g:/agent/rag-base/src/main/java/cn/hollis/llm/ragbase/RagBaseApplication.java)

## 首次使用建议

建议按下面顺序操作：

1. 初始化数据库
2. 加载样例数据
3. 查看文档管理页签中的预置文档
4. 选择策略并执行切片
5. 在索引管理中更新索引状态
6. 在检索日志中执行关键词检索
7. 在统计报表中查看结果

## 说明

- 语义切片为规则近似实现，不接入向量模型
- 当前版本适合作业、课程设计或 MVP 演示
- 如果你本地用的是旧版数据库结构，请先重建库再启动新版本
