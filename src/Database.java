import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

final class Database {

    private static String url;
    private static String user;
    private static String password;

    private Database() {
    }

    static void init(Path envFile) {
        Map<String, String> fileValues = readEnvFile(envFile);

        String host = requireText(fileValues, "DB_HOST");
        int port = parsePort(require(fileValues, "DB_PORT"));
        String name = requireText(fileValues, "DB_NAME");
        user = requireText(fileValues, "DB_USER");

        password = require(fileValues, "DB_PASSWORD");

        url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    }

    static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    static void testConnection() {
        try (Connection connection = getConnection()) {
            if (!connection.isValid(5)) {
                throw new SQLException("The connection is not valid.");
            }
        } catch (SQLException e) {
            throw new ConfigException("Cannot connect to MySQL: " + e.getMessage());
        }
    }

    @FunctionalInterface
    interface Work<T> {

        T run(Connection connection) throws SQLException;
    }

    static <T> T inTransaction(Work<T> work) {
        Connection connection = null;
        try {
            connection = getConnection();
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException e) {
                rollback(connection, e);
                throw new DataAccessException("Transaction failed: " + e.getMessage(), e);
            } catch (RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            original.addSuppressed(e);
        }
    }

    private static Map<String, String> readEnvFile(Path file) {
        Map<String, String> values = new HashMap<>();
        if (file == null || !Files.exists(file)) {
            return values;
        }
        try {
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).strip();
                String value = line.substring(eq + 1).strip();
                if (value.length() >= 2) {
                    char first = value.charAt(0);
                    char last = value.charAt(value.length() - 1);
                    if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                        value = value.substring(1, value.length() - 1);
                    }
                }
                values.put(key, value);
            }
        } catch (IOException e) {
            throw new ConfigException("Cannot read the .env file: " + e.getMessage());
        }
        return values;
    }

    private static String lookup(Map<String, String> fileValues, String key) {
        String fromOs = System.getenv(key);
        if (fromOs != null) {
            return fromOs;
        }
        return fileValues.get(key);
    }

    private static String require(Map<String, String> fileValues, String key) {
        String value = lookup(fileValues, key);
        if (value == null) {
            throw new ConfigException("Missing configuration key '" + key + "'. "
                    + "Set it in the .env file (see .env.example) or as an environment variable.");
        }
        return value;
    }

    private static String requireText(Map<String, String> fileValues, String key) {
        String value = require(fileValues, key).strip();
        if (value.isEmpty()) {
            throw new ConfigException("Configuration key '" + key + "' must not be empty.");
        }
        return value;
    }

    private static int parsePort(String raw) {
        try {
            int port = Integer.parseInt(raw.strip());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException e) {
            throw new ConfigException("DB_PORT must be a number between 1 and 65535.");
        }
    }
}
