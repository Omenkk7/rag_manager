package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record KnowledgeBaseRecord(Long id, String name, String theme, String description, Timestamp createdAt, int documentCount) {
}
