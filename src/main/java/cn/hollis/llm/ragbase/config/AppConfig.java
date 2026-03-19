package cn.hollis.llm.ragbase.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public record AppConfig(
        String dbUrl,
        String dbUsername,
        String dbPassword,
        boolean autoInit,
        boolean loadSampleData
) {

    public static AppConfig load() {
        Properties properties = new Properties();
        try (InputStream inputStream = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (inputStream != null) {
                properties.load(inputStream);
            }
        } catch (IOException e) {
            throw new IllegalStateException("加载 application.properties 失败", e);
        }

        return new AppConfig(
                read(properties, "db.url", "jdbc:mysql://127.0.0.1:3306/rag_base?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"),
                read(properties, "db.username", "root"),
                read(properties, "db.password", "123456"),
                Boolean.parseBoolean(read(properties, "db.autoInit", "false")),
                Boolean.parseBoolean(read(properties, "db.loadSampleData", "false"))
        );
    }

    private static String read(Properties properties, String key, String fallback) {
        return System.getProperty(key, properties.getProperty(key, fallback));
    }
}
