package cn.hollis.llm.ragbase.dao;

import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.UserRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    private final ConnectionManager connectionManager;

    public UserDao(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<UserRecord> findAll(String keyword, String role) {
        StringBuilder sql = new StringBuilder("SELECT id, username, display_name, role, created_at FROM Users WHERE 1=1");
        List<UserRecord> users = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (username LIKE ? OR display_name LIKE ?)");
            String likeValue = "%" + keyword.trim() + "%";
            params.add(likeValue);
            params.add(likeValue);
        }
        if (role != null && !role.isBlank()) {
            sql.append(" AND role = ?");
            params.add(role.trim());
        }
        sql.append(" ORDER BY id ASC");
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                users.add(new UserRecord(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("role"),
                        rs.getTimestamp("created_at")
                ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询用户失败", e);
        }
        return users;
    }

    public List<UserRecord> findAll() {
        return findAll(null, null);
    }

    public UserRecord findByUsername(String username) {
        String sql = "SELECT id, username, display_name, role, created_at FROM Users WHERE username = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new UserRecord(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("display_name"),
                        rs.getString("role"),
                        rs.getTimestamp("created_at")
                );
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Query user by username failed", e);
        }
    }

    public boolean verifyPassword(String username, String password) {
        String sql = "SELECT COUNT(*) FROM Users WHERE username = ? AND password = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, password);
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Verify user password failed", e);
        }
    }

    public UserRecord insert(String username, String password, String role) {
        String sql = "INSERT INTO Users(username, display_name, password, role) VALUES(?, ?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            String displayName = username;
            statement.setString(1, username);
            statement.setString(2, displayName);
            statement.setString(3, password);
            statement.setString(4, role);
            statement.executeUpdate();
            Long id = DaoSupport.readGeneratedId(statement);
            return new UserRecord(id, username, displayName, role, null);
        } catch (SQLException e) {
            throw new IllegalStateException("新增用户失败", e);
        }
    }
}
