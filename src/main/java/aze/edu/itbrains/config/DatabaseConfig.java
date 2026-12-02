package aze.edu.itbrains.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

/**
 * Database connection settings, read from environment variables so that no credentials are stored in source code.
 *
 * <ul>
 *     <li>{@code DB_URL} - JDBC URL (default: {@value #DEFAULT_URL})</li>
 *     <li>{@code DB_USER} - database user (default: {@value #DEFAULT_USER})</li>
 *     <li>{@code DB_PASSWORD} - database password (required)</li>
 * </ul>
 */
public final class DatabaseConfig {

    public static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/BankApp";
    public static final String DEFAULT_USER = "postgres";

    private final String url;
    private final String user;
    private final String password;

    public DatabaseConfig(String url, String user, String password) {
        this.url = Objects.requireNonNull(url, "url");
        this.user = Objects.requireNonNull(user, "user");
        this.password = Objects.requireNonNull(password, "password");
    }

    public static DatabaseConfig fromEnvironment() {
        return fromMap(System.getenv());
    }

    static DatabaseConfig fromMap(Map<String, String> env) {
        String password = env.get("DB_PASSWORD");
        if (password == null) {
            throw new IllegalStateException(
                    "DB_PASSWORD mühit dəyişəni təyin edilməyib. README faylındakı 'Configuration' bölməsinə baxın.");
        }
        return new DatabaseConfig(
                valueOrDefault(env.get("DB_URL"), DEFAULT_URL),
                valueOrDefault(env.get("DB_USER"), DEFAULT_USER),
                password);
    }

    private static String valueOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    @Override
    public String toString() {
        return "DatabaseConfig{url='" + url + "', user='" + user + "', password=***}";
    }
}
