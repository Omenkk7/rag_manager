USE rag_base;

INSERT INTO Users (username, display_name, password, role)
VALUES
('admin', '系统管理员', 'admin123', 'ADMIN'),
('reader', '普通用户', 'reader123', 'USER')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), password = VALUES(password), role = VALUES(role);

INSERT INTO KnowledgeBases (name, theme, description)
VALUES
('Java 基础库', 'Java', 'Java 基础知识资料'),
('RAG 项目库', 'RAG', 'RAG 系统设计与实践资料')
ON DUPLICATE KEY UPDATE theme = VALUES(theme), description = VALUES(description);

INSERT INTO ChunkStrategies (name, chunk_method, chunk_size, overlap_size, separator_rule, description)
VALUES
('固定长度-300', 'FIXED', 300, 30, '', '每片 300 字符，重叠 30'),
('段落切分', 'PARAGRAPH', 0, 0, '\\n\\n', '按段落切分'),
('语义近似切分', 'SEMANTIC', 220, 20, '。！？；', '按句聚合的语义近似版')
ON DUPLICATE KEY UPDATE chunk_method = VALUES(chunk_method), chunk_size = VALUES(chunk_size), overlap_size = VALUES(overlap_size), description = VALUES(description);

INSERT INTO Documents (title, type, file_path, content, status)
VALUES
('RAG 介绍', 'txt', 'samples/rag_intro.txt', 'RAG 是检索增强生成的简称。它通过先检索外部知识，再组织上下文供大模型回答问题。切片策略会影响召回质量。', 'PENDING_CHUNK'),
('Java JDBC 指南', 'md', 'samples/jdbc_guide.md', 'JDBC 是 Java 原生数据库访问标准。项目中通常通过 DriverManager 获取连接，并使用 PreparedStatement 防止 SQL 注入。', 'PENDING_CHUNK')
ON DUPLICATE KEY UPDATE type = VALUES(type), file_path = VALUES(file_path), content = VALUES(content), status = VALUES(status);

INSERT IGNORE INTO KBDocRelation(kb_id, doc_id)
SELECT kb.id, d.id
FROM KnowledgeBases kb
JOIN Documents d
WHERE (kb.name = 'RAG 项目库' AND d.title = 'RAG 介绍')
   OR (kb.name = 'Java 基础库' AND d.title = 'Java JDBC 指南');

DELETE i FROM IndexStatus i
JOIN Documents d ON d.id = i.document_id
WHERE d.title IN ('RAG 介绍', 'Java JDBC 指南');

DELETE c FROM DocumentChunks c
JOIN Documents d ON d.id = c.document_id
WHERE d.title IN ('RAG 介绍', 'Java JDBC 指南');

INSERT INTO DocumentChunks(document_id, strategy_id, sequence_no, chunk_content, char_count)
SELECT d.id, s.id, 1, 'RAG 是检索增强生成的简称。它通过先检索外部知识，再组织上下文供大模型回答问题。', CHAR_LENGTH('RAG 是检索增强生成的简称。它通过先检索外部知识，再组织上下文供大模型回答问题。')
FROM Documents d
JOIN ChunkStrategies s ON s.name = '语义近似切分'
WHERE d.title = 'RAG 介绍'
UNION ALL
SELECT d.id, s.id, 2, '切片策略会影响召回质量。好的切片能提升检索结果相关性。', CHAR_LENGTH('切片策略会影响召回质量。好的切片能提升检索结果相关性。')
FROM Documents d
JOIN ChunkStrategies s ON s.name = '语义近似切分'
WHERE d.title = 'RAG 介绍'
UNION ALL
SELECT d.id, s.id, 1, 'JDBC 是 Java 原生数据库访问标准。项目中通常通过 DriverManager 获取连接。', CHAR_LENGTH('JDBC 是 Java 原生数据库访问标准。项目中通常通过 DriverManager 获取连接。')
FROM Documents d
JOIN ChunkStrategies s ON s.name = '固定长度-300'
WHERE d.title = 'Java JDBC 指南'
UNION ALL
SELECT d.id, s.id, 2, '使用 PreparedStatement 可以降低 SQL 注入风险，事务控制决定多表写入的一致性。', CHAR_LENGTH('使用 PreparedStatement 可以降低 SQL 注入风险，事务控制决定多表写入的一致性。')
FROM Documents d
JOIN ChunkStrategies s ON s.name = '固定长度-300'
WHERE d.title = 'Java JDBC 指南';

INSERT INTO IndexStatus(document_id, chunk_id, target_type, status, message)
SELECT d.id, NULL, 'DOCUMENT', 'INDEXED', '预置文档已索引'
FROM Documents d
WHERE d.title IN ('RAG 介绍', 'Java JDBC 指南');

INSERT INTO IndexStatus(document_id, chunk_id, target_type, status, message)
SELECT c.document_id, c.id, 'CHUNK', 'INDEXED', '预置切片已索引'
FROM DocumentChunks c
JOIN Documents d ON d.id = c.document_id
WHERE d.title IN ('RAG 介绍', 'Java JDBC 指南');

UPDATE Documents
SET status = 'INDEXED'
WHERE title IN ('RAG 介绍', 'Java JDBC 指南');
