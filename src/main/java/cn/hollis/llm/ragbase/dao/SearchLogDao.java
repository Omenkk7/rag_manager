package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.PagedResult;
import cn.hollis.llm.ragbase.model.SearchLogRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SearchLogDao {

    private final ConnectionManager connectionManager;

    public SearchLogDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public SearchLogRecord insert(String keyword, String hitChunks, int hitCount, long elapsedMs) {
        String sql = "INSERT INTO SearchLogs(keyword, hit_chunks, hit_count, elapsed_ms) VALUES(?, ?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, keyword);
            statement.setString(2, hitChunks);
            statement.setInt(3, hitCount);
            statement.setLong(4, elapsedMs);
            statement.executeUpdate();
            Long id = DaoSupport.readGeneratedId(statement);
            return findById(id == null ? -1L : id);
        } catch (SQLException e) {
            throw new IllegalStateException("写入检索日志失败", e);
        }
    }

    public PagedResult<SearchLogRecord> findPaged(String keyword, int page, int size) {
        String filter = keyword == null ? "" : keyword.trim();
        String countSql = "SELECT COUNT(*) FROM SearchLogs WHERE (? = '' OR keyword LIKE ?)";
        String dataSql = """
                SELECT id, keyword, hit_chunks, hit_count, elapsed_ms, searched_at
                FROM SearchLogs
                WHERE (? = '' OR keyword LIKE ?)
                ORDER BY id ASC, searched_at ASC
                LIMIT ? OFFSET ?
                """;
        long total;
        List<SearchLogRecord> items = new ArrayList<>();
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
                statement.setInt(3, size);
                statement.setInt(4, Math.max(0, page - 1) * size);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        items.add(new SearchLogRecord(
                                rs.getLong("id"),
                                rs.getString("keyword"),
                                rs.getString("hit_chunks"),
                                rs.getInt("hit_count"),
                                rs.getLong("elapsed_ms"),
                                rs.getTimestamp("searched_at")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询检索日志失败", e);
        }
        return new PagedResult<>(items, total);
    }

    private SearchLogRecord findById(long id) {
        String sql = "SELECT id, keyword, hit_chunks, hit_count, elapsed_ms, searched_at FROM SearchLogs WHERE id = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return new SearchLogRecord(
                            rs.getLong("id"),
                            rs.getString("keyword"),
                            rs.getString("hit_chunks"),
                            rs.getInt("hit_count"),
                            rs.getLong("elapsed_ms"),
                            rs.getTimestamp("searched_at")
                    );
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询检索日志失败", e);
        }
    }

    private void bindKeyword(PreparedStatement statement, String keyword) throws SQLException {
        statement.setString(1, keyword);
        statement.setString(2, "%" + keyword + "%");
    }
}
