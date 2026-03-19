package cn.hollis.llm.ragbase.db;

import cn.hollis.llm.ragbase.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionManager {

    private final AppConfig appConfig;

    public ConnectionManager(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(appConfig.dbUrl(), appConfig.dbUsername(), appConfig.dbPassword());
    }
}
