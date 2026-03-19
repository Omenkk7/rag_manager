package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record UserRecord(Long id, String username, String displayName, String role, Timestamp createdAt) {
}
