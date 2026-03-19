package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.ReportRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportDao {

    private final ConnectionManager connectionManager;

    public ReportDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<ReportRow> documentChunkCounts() {
        return query("""
                SELECT d.title AS name, COUNT(c.id) AS value
                FROM Documents d
                LEFT JOIN DocumentChunks c ON c.document_id = d.id
                GROUP BY d.id, d.title
                ORDER BY value DESC, d.id DESC
                """);
    }

    public List<ReportRow> knowledgeBaseDocCounts() {
        return query("""
                SELECT kb.name AS name, COUNT(rel.doc_id) AS value
                FROM KnowledgeBases kb
                LEFT JOIN KBDocRelation rel ON rel.kb_id = kb.id
                GROUP BY kb.id, kb.name
                ORDER BY value DESC, kb.id DESC
                """);
    }

    public List<ReportRow> searchHotKeywords() {
        return query("""
                SELECT keyword AS name, COUNT(*) AS value
                FROM SearchLogs
                GROUP BY keyword
                ORDER BY value DESC, MAX(searched_at) DESC
                """);
    }

    private List<ReportRow> query(String sql) {
        List<ReportRow> items = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                items.add(new ReportRow(rs.getString("name"), rs.getLong("value")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询统计报表失败", e);
        }
        return items;
    }
}
