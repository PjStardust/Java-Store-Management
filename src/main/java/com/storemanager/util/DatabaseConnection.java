package com.storemanager.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/store_manager?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static DatabaseConnection instance;
    private Connection connection;

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConnection() {
        this.url = resolveConfig("STOREMANAGER_DB_URL", "storemanager.db.url", DEFAULT_URL);
        this.user = resolveConfig("STOREMANAGER_DB_USER", "storemanager.db.user", DEFAULT_USER);
        this.password = resolveConfig("STOREMANAGER_DB_PASSWORD", "storemanager.db.password", DEFAULT_PASSWORD);
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    public synchronized void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ignored) {
            } finally {
                connection = null;
            }
        }
    }

    private static String resolveConfig(String envKey, String propKey, String defaultValue) {
        String propVal = System.getProperty(propKey);
        if (propVal != null && !propVal.isBlank()) {
            return propVal;
        }
        String envVal = System.getenv(envKey);
        if (envVal != null) {
            return envVal;
        }
        return defaultValue;
    }
}
