package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record DocumentRecord(
        Long id,
        String title,
        String type,
        String filePath,
        String content,
        String status,
        Timestamp uploadTime
) {
}
