package cn.hollis.llm.ragbase.db;

import cn.hollis.llm.ragbase.config.AppConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DatabaseBootstrap {

    private final ConnectionManager connectionManager;
    private final AppConfig appConfig;

    public DatabaseBootstrap(ConnectionManager connectionManager, AppConfig appConfig) {
        this.connectionManager = connectionManager;
        this.appConfig = appConfig;
    }

    public void initializeIfNeeded() {
        if (!appConfig.autoInit()) {
            return;
        }
        initializeSchema();
        if (appConfig.loadSampleData()) {
            loadSampleData();
        }
    }

    public void initializeSchema() {
        runScript("db/schema.sql");
    }

    public void loadSampleData() {
        runScript("db/sample_data.sql");
    }

    private void runScript(String resourcePath) {
        List<String> statements = readStatements(resourcePath);
        try (Connection connection = connectionManager.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : statements) {
                    statement.execute(sql);
                }
            }
            connection.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("执行脚本失败: " + resourcePath, e);
        }
    }

    private List<String> readStatements(String resourcePath) {
        List<String> statements = new ArrayList<>();
        StringBuilder builder = new StringBuilder();
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("未找到资源: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                        continue;
                    }
                    builder.append(line).append('\n');
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取脚本失败: " + resourcePath, e);
        }

        for (String sql : builder.toString().split(";\\s*\\n")) {
            String trimmed = sql.trim();
            if (!trimmed.isEmpty()) {
                statements.add(trimmed);
            }
        }
        return statements;
    }
}
