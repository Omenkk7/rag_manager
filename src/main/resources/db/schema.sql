CREATE DATABASE IF NOT EXISTS rag_base
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE rag_base;

CREATE TABLE IF NOT EXISTS Users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    password VARCHAR(128) NOT NULL,
    role VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

SET @users_has_password := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'Users'
      AND COLUMN_NAME = 'password'
);

SET @users_add_password_sql := IF(
    @users_has_password = 0,
    'ALTER TABLE Users ADD COLUMN password VARCHAR(128) NOT NULL DEFAULT ''123456'' AFTER display_name',
    'SELECT 1'
);

PREPARE users_add_password_stmt FROM @users_add_password_sql;
EXECUTE users_add_password_stmt;
DEALLOCATE PREPARE users_add_password_stmt;

UPDATE Users
SET password = '123456'
WHERE password IS NULL OR password = '';

CREATE TABLE IF NOT EXISTS KnowledgeBases (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(128) NOT NULL UNIQUE,
    theme VARCHAR(128) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ChunkStrategies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(128) NOT NULL UNIQUE,
    chunk_method VARCHAR(32) NOT NULL,
    chunk_size INT,
    overlap_size INT,
    separator_rule VARCHAR(128),
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS Documents (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    type VARCHAR(64) NOT NULL,
    file_path VARCHAR(255),
    content TEXT,
    status VARCHAR(32) NOT NULL,
    upload_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS KBDocRelation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    kb_id BIGINT NOT NULL,
    doc_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_kb_doc UNIQUE (kb_id, doc_id),
    CONSTRAINT fk_kb_doc_kb FOREIGN KEY (kb_id) REFERENCES KnowledgeBases(id),
    CONSTRAINT fk_kb_doc_doc FOREIGN KEY (doc_id) REFERENCES Documents(id)
);

CREATE TABLE IF NOT EXISTS DocumentChunks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    document_id BIGINT NOT NULL,
    strategy_id BIGINT NOT NULL,
    sequence_no INT NOT NULL,
    chunk_content TEXT NOT NULL,
    char_count INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doc_chunks_doc FOREIGN KEY (document_id) REFERENCES Documents(id),
    CONSTRAINT fk_doc_chunks_strategy FOREIGN KEY (strategy_id) REFERENCES ChunkStrategies(id)
);

CREATE TABLE IF NOT EXISTS IndexStatus (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    document_id BIGINT NOT NULL,
    chunk_id BIGINT NULL,
    target_type VARCHAR(16) NOT NULL DEFAULT 'DOCUMENT',
    status VARCHAR(32) NOT NULL,
    message VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_index_status_doc FOREIGN KEY (document_id) REFERENCES Documents(id),
    CONSTRAINT fk_index_status_chunk FOREIGN KEY (chunk_id) REFERENCES DocumentChunks(id)
);

-- Upgrade old IndexStatus tables that were created before chunk-level indexing was introduced.
SET @index_status_has_chunk_id := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'IndexStatus'
      AND COLUMN_NAME = 'chunk_id'
);

SET @index_status_add_chunk_id_sql := IF(
    @index_status_has_chunk_id = 0,
    'ALTER TABLE IndexStatus ADD COLUMN chunk_id BIGINT NULL AFTER document_id',
    'SELECT 1'
);

PREPARE index_status_add_chunk_id_stmt FROM @index_status_add_chunk_id_sql;
EXECUTE index_status_add_chunk_id_stmt;
DEALLOCATE PREPARE index_status_add_chunk_id_stmt;

SET @index_status_has_target_type := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'IndexStatus'
      AND COLUMN_NAME = 'target_type'
);

SET @index_status_add_target_type_sql := IF(
    @index_status_has_target_type = 0,
    'ALTER TABLE IndexStatus ADD COLUMN target_type VARCHAR(16) NOT NULL DEFAULT ''DOCUMENT'' AFTER chunk_id',
    'SELECT 1'
);

PREPARE index_status_add_target_type_stmt FROM @index_status_add_target_type_sql;
EXECUTE index_status_add_target_type_stmt;
DEALLOCATE PREPARE index_status_add_target_type_stmt;

UPDATE IndexStatus
SET target_type = 'DOCUMENT'
WHERE target_type IS NULL OR target_type = '';

CREATE TABLE IF NOT EXISTS SearchLogs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    keyword VARCHAR(255) NOT NULL,
    hit_chunks VARCHAR(500),
    hit_count INT NOT NULL,
    elapsed_ms BIGINT NOT NULL,
    searched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
