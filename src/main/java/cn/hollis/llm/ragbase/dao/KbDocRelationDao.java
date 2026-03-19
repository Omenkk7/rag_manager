package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.KbDocRelationRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class KbDocRelationDao {

    private final ConnectionManager connectionManager;

    public KbDocRelationDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public void bind(long kbId, long docId) {
        String sql = "INSERT IGNORE INTO KBDocRelation(kb_id, doc_id) VALUES(?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, kbId);
            statement.setLong(2, docId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("绑定知识库与文档失败", e);
        }
    }

    public List<KbDocRelationRecord> findAll(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT rel.id, rel.kb_id, kb.name AS kb_name, rel.doc_id, d.title AS document_title, rel.created_at
                FROM KBDocRelation rel
                JOIN KnowledgeBases kb ON kb.id = rel.kb_id
                JOIN Documents d ON d.id = rel.doc_id
                WHERE 1=1
                """);
        List<KbDocRelationRecord> items = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (kb.name LIKE ? OR d.title LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        sql.append(" ORDER BY rel.id ASC");
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(new KbDocRelationRecord(
                            rs.getLong("id"),
                            rs.getLong("kb_id"),
                            rs.getString("kb_name"),
                            rs.getLong("doc_id"),
                            rs.getString("document_title"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询知识库关联失败", e);
        }
        return items;
    }

    public List<KbDocRelationRecord> findAll() {
        return findAll(null);
    }
}
