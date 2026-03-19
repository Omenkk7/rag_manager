package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.DocumentChunkRecord;
import cn.hollis.llm.ragbase.model.PagedResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DocumentChunkDao {

    private final ConnectionManager connectionManager;

    public DocumentChunkDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public PagedResult<DocumentChunkRecord> findPaged(String keyword, int page, int size) {
        String filter = keyword == null ? "" : keyword.trim();
        String countSql = """
                SELECT COUNT(*)
                FROM DocumentChunks c
                JOIN Documents d ON d.id = c.document_id
                WHERE (? = '' OR d.title LIKE ? OR c.chunk_content LIKE ?)
                """;
        String dataSql = """
                SELECT c.id, c.document_id, d.title AS document_title, c.sequence_no, c.chunk_content, c.char_count,
                       c.strategy_id, s.name AS strategy_name, c.created_at
                FROM DocumentChunks c
                JOIN Documents d ON d.id = c.document_id
                JOIN ChunkStrategies s ON s.id = c.strategy_id
                WHERE (? = '' OR d.title LIKE ? OR c.chunk_content LIKE ?)
                ORDER BY c.document_id ASC, c.sequence_no ASC
                LIMIT ? OFFSET ?
                """;

        long total;
        List<DocumentChunkRecord> items = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection()) {
            try (PreparedStatement countStatement = connection.prepareStatement(countSql)) {
                bindKeyword(countStatement, filter);
                try (ResultSet rs = countStatement.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(dataSql)) {
                bindKeyword(statement, filter);
                statement.setInt(4, size);
                statement.setInt(5, Math.max(0, page - 1) * size);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        items.add(new DocumentChunkRecord(
                                rs.getLong("id"),
                                rs.getLong("document_id"),
                                rs.getString("document_title"),
                                rs.getInt("sequence_no"),
                                rs.getString("chunk_content"),
                                rs.getInt("char_count"),
                                rs.getLong("strategy_id"),
                                rs.getString("strategy_name"),
                                rs.getTimestamp("created_at")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询切片失败", e);
        }
        return new PagedResult<>(items, total);
    }

    public List<DocumentChunkRecord> searchByKeyword(String keyword) {
        String sql = """
                SELECT c.id, c.document_id, d.title AS document_title, c.sequence_no, c.chunk_content, c.char_count,
                       c.strategy_id, s.name AS strategy_name, c.created_at
                FROM DocumentChunks c
                JOIN Documents d ON d.id = c.document_id
                JOIN ChunkStrategies s ON s.id = c.strategy_id
                WHERE c.chunk_content LIKE ?
                ORDER BY c.document_id ASC, c.sequence_no ASC
                LIMIT 20
                """;
        List<DocumentChunkRecord> items = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + keyword.trim() + "%");
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(new DocumentChunkRecord(
                            rs.getLong("id"),
                            rs.getLong("document_id"),
                            rs.getString("document_title"),
                            rs.getInt("sequence_no"),
                            rs.getString("chunk_content"),
                            rs.getInt("char_count"),
                            rs.getLong("strategy_id"),
                            rs.getString("strategy_name"),
                            rs.getTimestamp("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("检索切片失败", e);
        }
        return items;
    }

    private void bindKeyword(PreparedStatement statement, String keyword) throws SQLException {
        String like = "%" + keyword + "%";
        statement.setString(1, keyword);
        statement.setString(2, like);
        statement.setString(3, like);
    }
}
