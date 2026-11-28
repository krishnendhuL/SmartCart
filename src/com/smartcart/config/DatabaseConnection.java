package com.smartcart.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages database connectivity for the SmartCart application.
 * Follows the Singleton pattern to provide a centralized connection factory.
 * 
 * Credentials and host configurations are read from environment variables to avoid
 * hardcoding sensitive information in the source code.
 */
public class DatabaseConnection {

    // Default configuration values
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DB_NAME = "smartcart_db";
    private static final String DEFAULT_USER = "root";

    // JDBC Driver class name for MySQL Connector/J 8+
    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    static {
        try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            System.err.println("CRITICAL: MySQL JDBC Driver not found in classpath!");
            System.err.println("Make sure mysql-connector-j-8.x.x.jar is added to the classpath.");
        }
    }

    /**
     * Resolves the database password from environment variables.
     * Checks SMARTCART_DB_PASSWORD first, then DB_PASSWORD, then MYSQL_PWD.
     * Defaults to empty string if none are defined.
     */
    public static String getPassword() {
        String password = System.getenv("SMARTCART_DB_PASSWORD");
        if (password != null) {
            return password;
        }
        password = System.getenv("DB_PASSWORD");
        if (password != null) {
            return password;
        }
        password = System.getenv("MYSQL_PWD");
        if (password != null) {
            return password;
        }
        return ""; // Fallback for local password-less root installations
    }

    public static String getHost() {
        String host = System.getenv("SMARTCART_DB_HOST");
        return (host != null && !host.trim().isEmpty()) ? host.trim() : DEFAULT_HOST;
    }

    public static String getPort() {
        String port = System.getenv("SMARTCART_DB_PORT");
        return (port != null && !port.trim().isEmpty()) ? port.trim() : DEFAULT_PORT;
    }

    public static String getDatabaseName() {
        String dbName = System.getenv("SMARTCART_DB_NAME");
        return (dbName != null && !dbName.trim().isEmpty()) ? dbName.trim() : DEFAULT_DB_NAME;
    }

    public static String getUser() {
        String user = System.getenv("SMARTCART_DB_USER");
        return (user != null && !user.trim().isEmpty()) ? user.trim() : DEFAULT_USER;
    }

    /**
     * Constructs the standard JDBC connection URL.
     */
    public static String getJdbcUrl() {
        return String.format(
            "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8",
            getHost(), getPort(), getDatabaseName()
        );
    }

    /**
     * Establishes and returns a new JDBC Connection.
     * 
     * @return active java.sql.Connection
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getJdbcUrl(), getUser(), getPassword());
    }

    /**
     * Quick connection test method.
     * 
     * @return true if database responds, false otherwise
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
