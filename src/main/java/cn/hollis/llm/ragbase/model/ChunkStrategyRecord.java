package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record ChunkStrategyRecord(
        Long id,
        String name,
        String method,
        Integer chunkSize,
        Integer overlapSize,
        String separatorRule,
        String description,
        Timestamp createdAt
) {
}
