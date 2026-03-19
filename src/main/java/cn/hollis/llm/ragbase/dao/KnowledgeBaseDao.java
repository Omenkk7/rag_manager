package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.KnowledgeBaseRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KnowledgeBaseDao {

    private final ConnectionManager connectionManager;

    public KnowledgeBaseDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<KnowledgeBaseRecord> findAll(String keyword, String theme) {
        StringBuilder sql = new StringBuilder("""
                SELECT kb.id, kb.name, kb.theme, kb.description, kb.created_at, COUNT(rel.doc_id) AS document_count
                FROM KnowledgeBases kb
                LEFT JOIN KBDocRelation rel ON rel.kb_id = kb.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (kb.name LIKE ? OR kb.description LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        if (theme != null && !theme.isBlank()) {
            sql.append(" AND kb.theme LIKE ?");
            params.add("%" + theme.trim() + "%");
        }
        sql.append("""
                GROUP BY kb.id, kb.name, kb.theme, kb.description, kb.created_at
                ORDER BY kb.id ASC
                """);
        List<KnowledgeBaseRecord> items = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(new KnowledgeBaseRecord(
                            rs.getLong("id"),
                            rs.getString("name"),
                            rs.getString("theme"),
                            rs.getString("description"),
                            rs.getTimestamp("created_at"),
                            rs.getInt("document_count")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询知识库失败", e);
        }
        return items;
    }

    public List<KnowledgeBaseRecord> findAll() {
        return findAll(null, null);
    }

    public KnowledgeBaseRecord insert(String name, String theme, String description) {
        String sql = "INSERT INTO KnowledgeBases(name, theme, description) VALUES(?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, theme);
            statement.setString(3, description);
            statement.executeUpdate();
            Long id = DaoSupport.readGeneratedId(statement);
            return findById(id == null ? -1L : id);
        } catch (SQLException e) {
            throw new IllegalStateException("新增知识库失败", e);
        }
    }

    public KnowledgeBaseRecord findById(long id) {
        String sql = """
                SELECT kb.id, kb.name, kb.theme, kb.description, kb.created_at, COUNT(rel.doc_id) AS document_count
                FROM KnowledgeBases kb
                LEFT JOIN KBDocRelation rel ON rel.kb_id = kb.id
                WHERE kb.id = ?
                GROUP BY kb.id, kb.name, kb.theme, kb.description, kb.created_at
                """;
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new KnowledgeBaseRecord(
                            rs.getLong("id"),
                            rs.getString("name"),
                            rs.getString("theme"),
                            rs.getString("description"),
                            rs.getTimestamp("created_at"),
                            rs.getInt("document_count")
                    );
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询知识库失败", e);
        }
    }
}
