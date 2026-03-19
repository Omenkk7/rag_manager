package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record SearchLogRecord(
        Long id,
        String keyword,
        String hitChunks,
        Integer hitCount,
        Long elapsedMs,
        Timestamp searchedAt
) {
}
