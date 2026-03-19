package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record DocumentChunkRecord(
        Long id,
        Long documentId,
        String documentTitle,
        Integer sequenceNo,
        String content,
        Integer charCount,
        Long strategyId,
        String strategyName,
        Timestamp createdAt
) {
}
