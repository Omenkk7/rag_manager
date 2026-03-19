package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.DocumentRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DocumentDao {

    private final ConnectionManager connectionManager;

    public DocumentDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<DocumentRecord> findAll(String keyword, String type, String status) {
        StringBuilder sql = new StringBuilder("SELECT id, title, type, file_path, content, status, upload_time FROM Documents WHERE 1=1");
        List<DocumentRecord> documents = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (title LIKE ? OR file_path LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        if (type != null && !type.isBlank()) {
            sql.append(" AND type = ?");
            params.add(type.trim());
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND status = ?");
            params.add(status.trim());
        }
        sql.append(" ORDER BY id ASC, upload_time ASC");
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    documents.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询文档失败", e);
        }
        return documents;
    }

    public List<DocumentRecord> findAllBasic() {
        return findAll();
    }

    public List<DocumentRecord> findAll() {
        return findAll(null, null, null);
    }

    public DocumentRecord findById(long id) {
        String sql = "SELECT id, title, type, file_path, content, status, upload_time FROM Documents WHERE id = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询文档失败", e);
        }
    }

    public DocumentRecord insert(String title, String type, String filePath, String content, String status) {
        String sql = "INSERT INTO Documents(title, type, file_path, content, status) VALUES(?, ?, ?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, title);
            statement.setString(2, type);
            statement.setString(3, emptyToNull(filePath));
            statement.setString(4, emptyToNull(content));
            statement.setString(5, status);
            statement.executeUpdate();
            Long id = DaoSupport.readGeneratedId(statement);
            return findById(id == null ? -1L : id);
        } catch (SQLException e) {
            throw new IllegalStateException("新增文档失败", e);
        }
    }

    public void updateStatus(long id, String status) {
        String sql = "UPDATE Documents SET status = ? WHERE id = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新文档状态失败", e);
        }
    }

    private DocumentRecord mapRow(ResultSet rs) throws SQLException {
        return new DocumentRecord(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("type"),
                rs.getString("file_path"),
                rs.getString("content"),
                rs.getString("status"),
                rs.getTimestamp("upload_time")
        );
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }
}
