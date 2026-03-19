package cn.hollis.llm.ragbase.model;

import java.sql.Timestamp;

public record KbDocRelationRecord(
        Long id,
        Long kbId,
        String kbName,
        Long documentId,
        String documentTitle,
        Timestamp createdAt
) {
}
