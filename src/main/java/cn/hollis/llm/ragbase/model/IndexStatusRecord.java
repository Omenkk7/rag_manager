package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record IndexStatusRecord(
        Long id,
        Long documentId,
        String documentTitle,
        String status,
        String message,
        Timestamp updatedAt
) {
}
