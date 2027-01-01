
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
    private static Connection connection;

    private Database() {
    }

    static void init() {
        Map<String, String> values = readEnvFile(Path.of(".env"));
        String host = requireText(values, "DB_HOST");
        int port = parsePort(require(values, "DB_PORT"));
        String name = requireText(values, "DB_NAME");
        user = requireText(values, "DB_USER");
        password = require(values, "DB_PASSWORD");
        url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
        getConnection();
    }

    static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(url, user, password);
            }
            return connection;
        } catch (SQLException e) {
            throw new CustomException("Cannot connect to MySQL: " + e.getMessage(), e);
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
            throw new CustomException("Cannot read the .env file: " + e.getMessage(), e);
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
            throw new CustomException("Missing configuration key '" + key + "'. "
                    + "Set it in the .env file (see .env.example) or as an environment variable.");
        }
        return value;
    }

    private static String requireText(Map<String, String> fileValues, String key) {
        String value = require(fileValues, key).strip();
        if (value.isEmpty()) {
            throw new CustomException("Configuration key '" + key + "' must not be empty.");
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
            throw new CustomException("DB_PORT must be a number between 1 and 65535.");
        }
    }
}
