package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.IndexStatusRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class EnhancedIndexStatusDao {

    private final ConnectionManager connectionManager;

    public EnhancedIndexStatusDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<IndexStatusRecord> findAll(String keyword, String status) {
        StringBuilder sql = new StringBuilder("""
                SELECT i.id,
                       i.document_id,
                       CASE
                           WHEN i.target_type = 'CHUNK' THEN CONCAT(d.title, ' #', c.sequence_no)
                           ELSE d.title
                       END AS document_title,
                       i.status,
                       i.message,
                       i.updated_at
                FROM IndexStatus i
                JOIN Documents d ON d.id = i.document_id
                LEFT JOIN DocumentChunks c ON c.id = i.chunk_id
                WHERE 1=1
                """);
        List<IndexStatusRecord> items = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (d.title LIKE ? OR i.message LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND i.status = ?");
            params.add(status.trim());
        }
        sql.append("""
                 ORDER BY d.id ASC,
                          CASE WHEN i.target_type = 'DOCUMENT' THEN 0 ELSE 1 END,
                          c.sequence_no ASC,
                          i.updated_at ASC
                """);
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(new IndexStatusRecord(
                            rs.getLong("id"),
                            rs.getLong("document_id"),
                            rs.getString("document_title"),
                            rs.getString("status"),
                            rs.getString("message"),
                            rs.getTimestamp("updated_at")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Query index status failed", e);
        }
        return items;
    }

    public List<IndexStatusRecord> findAll() {
        return findAll(null, null);
    }

    public void updateStatus(long indexStatusId, String status, String message) {
        String selectSql = "SELECT document_id, target_type FROM IndexStatus WHERE id = ?";
        String updateSql = "UPDATE IndexStatus SET status = ?, message = ? WHERE id = ?";
        try (Connection connection = connectionManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long documentId;
                String targetType;
                try (PreparedStatement select = connection.prepareStatement(selectSql)) {
                    select.setLong(1, indexStatusId);
                    try (ResultSet rs = select.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Index status record not found");
                        }
                        documentId = rs.getLong("document_id");
                        targetType = rs.getString("target_type");
                    }
                }

                try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                    update.setString(1, status);
                    update.setString(2, message);
                    update.setLong(3, indexStatusId);
                    update.executeUpdate();
                }

                if ("DOCUMENT".equalsIgnoreCase(targetType)) {
                    updateDocumentStatus(connection, documentId, mapDocumentStatus(status));
                } else {
                    String documentIndexStatus = deriveDocumentIndexStatus(connection, documentId);
                    upsertDocumentIndexStatus(connection, documentId, documentIndexStatus, "Aggregated from chunk index statuses");
                    updateDocumentStatus(connection, documentId, mapDocumentStatus(documentIndexStatus));
                }

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Update index status failed", e);
        }
    }

    private String deriveDocumentIndexStatus(Connection connection, long documentId) throws SQLException {
        String sql = """
                SELECT COUNT(*) AS total_count,
                       SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END) AS failed_count,
                       SUM(CASE WHEN status = 'INDEXING' THEN 1 ELSE 0 END) AS indexing_count,
                       SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_count
                FROM IndexStatus
                WHERE document_id = ? AND target_type = 'CHUNK'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, documentId);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                int total = rs.getInt("total_count");
                int failed = rs.getInt("failed_count");
                int indexing = rs.getInt("indexing_count");
                int pending = rs.getInt("pending_count");
                if (total == 0 || pending > 0) {
                    return "PENDING";
                }
                if (failed > 0) {
                    return "FAILED";
                }
                if (indexing > 0) {
                    return "INDEXING";
                }
                return "INDEXED";
            }
        }
    }

    private void upsertDocumentIndexStatus(Connection connection, long documentId, String status, String message) throws SQLException {
        String updateSql = """
                UPDATE IndexStatus
                SET status = ?, message = ?
                WHERE document_id = ? AND target_type = 'DOCUMENT' AND chunk_id IS NULL
                """;
        String insertSql = """
                INSERT INTO IndexStatus(document_id, chunk_id, target_type, status, message)
                VALUES(?, ?, 'DOCUMENT', ?, ?)
                """;
        try (PreparedStatement update = connection.prepareStatement(updateSql)) {
            update.setString(1, status);
            update.setString(2, message);
            update.setLong(3, documentId);
            int affected = update.executeUpdate();
            if (affected == 0) {
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setLong(1, documentId);
                    insert.setNull(2, Types.BIGINT);
                    insert.setString(3, status);
                    insert.setString(4, message);
                    insert.executeUpdate();
                }
            }
        }
    }

    private void updateDocumentStatus(Connection connection, long documentId, String status) throws SQLException {
        String sql = "UPDATE Documents SET status = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, documentId);
            statement.executeUpdate();
        }
    }

    private String mapDocumentStatus(String indexStatus) {
        if ("INDEXING".equalsIgnoreCase(indexStatus)) {
            return "INDEXING";
        }
        if ("INDEXED".equalsIgnoreCase(indexStatus)) {
            return "INDEXED";
        }
        if ("FAILED".equalsIgnoreCase(indexStatus)) {
            return "FAILED";
        }
        return "CHUNKED";
    }
}
