package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ChunkStrategyDao {

    private final ConnectionManager connectionManager;

    public ChunkStrategyDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<ChunkStrategyRecord> findAll(String keyword, String method) {
        StringBuilder sql = new StringBuilder("SELECT id, name, chunk_method, chunk_size, overlap_size, separator_rule, description, created_at FROM ChunkStrategies WHERE 1=1");
        List<ChunkStrategyRecord> items = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (name LIKE ? OR description LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        if (method != null && !method.isBlank()) {
            sql.append(" AND chunk_method = ?");
            params.add(method.trim());
        }
        sql.append(" ORDER BY id ASC");
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询策略失败", e);
        }
        return items;
    }

    public List<ChunkStrategyRecord> findAll() {
        return findAll(null, null);
    }

    public ChunkStrategyRecord findById(long id) {
        String sql = "SELECT id, name, chunk_method, chunk_size, overlap_size, separator_rule, description, created_at FROM ChunkStrategies WHERE id = ?";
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
            throw new IllegalStateException("查询策略失败", e);
        }
    }

    public ChunkStrategyRecord insert(String name, String method, Integer chunkSize, Integer overlapSize, String separatorRule, String description) {
        String sql = "INSERT INTO ChunkStrategies(name, chunk_method, chunk_size, overlap_size, separator_rule, description) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, method);
            if (chunkSize == null) {
                statement.setNull(3, java.sql.Types.INTEGER);
            } else {
                statement.setInt(3, chunkSize);
            }
            if (overlapSize == null) {
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setInt(4, overlapSize);
            }
            statement.setString(5, separatorRule);
            statement.setString(6, description);
            statement.executeUpdate();
            Long id = DaoSupport.readGeneratedId(statement);
            return findById(id == null ? -1L : id);
        } catch (SQLException e) {
            throw new IllegalStateException("新增策略失败", e);
        }
    }

    private ChunkStrategyRecord mapRow(ResultSet rs) throws SQLException {
        return new ChunkStrategyRecord(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("chunk_method"),
                (Integer) rs.getObject("chunk_size"),
                (Integer) rs.getObject("overlap_size"),
                rs.getString("separator_rule"),
                rs.getString("description"),
                rs.getTimestamp("created_at")
        );
    }
}
