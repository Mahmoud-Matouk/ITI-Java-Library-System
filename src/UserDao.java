
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class UserDao {

    private static final String COLUMNS = "id, name, phone, username, `password`, role, active";

    private UserDao() {
    }

    static Optional<User> findByUsername(String username) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE username = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the user.", e);
        }
    }

    static Optional<User> findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load user " + id + ".", e);
        }
    }

    static List<User> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY id";
        List<User> users = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapUser(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load users.", e);
        }
    }

    static boolean usernameExists(String username) {
        return exists("SELECT 1 FROM users WHERE username = ? LIMIT 1", username);
    }

    static boolean phoneExists(String phone) {
        return exists("SELECT 1 FROM users WHERE phone = ? LIMIT 1", phone);
    }

    private static boolean exists(String sql, String value) {
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check existing users.", e);
        }
    }

    static int insert(String name, String phone, String username, String passwordHash, Role role, boolean active) {
        String sql = "INSERT INTO users (name, phone, username, `password`, role, active) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, username);
            ps.setString(4, passwordHash);
            ps.setString(5, role.name());
            ps.setBoolean(6, active);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new DataAccessException("User was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) || e.getErrorCode() == 1062) {
                throw new ValidationException("Username or phone number is already in use.");
            }
            throw new DataAccessException("Could not create the user.", e);
        }
    }

    static void updatePassword(int userId, String passwordHash) {
        String sql = "UPDATE users SET `password` = ? WHERE id = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the password.", e);
        }
    }

    static void updateActive(int userId, boolean active) {
        String sql = "UPDATE users SET active = ? WHERE id = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the user's status.", e);
        }
    }

    static int count() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DataAccessException("Could not count users.", e);
        }
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String name = rs.getString("name");
        String phone = rs.getString("phone");
        String username = rs.getString("username");
        String hash = rs.getString("password");
        boolean active = rs.getBoolean("active");
        Role role;
        try {
            role = Role.valueOf(rs.getString("role"));
        } catch (IllegalArgumentException e) {
            throw new DataAccessException("Unknown role in the database.", e);
        }
        switch (role) {
            case ADMIN:
                return new Admin(id, name, phone, username, hash, active);
            case LIBRARIAN:
                return new Librarian(id, name, phone, username, hash, active);
            case CUSTOMER:
                return new Customer(id, name, phone, username, hash, active);
            default:
                throw new DataAccessException("Unknown role in the database: " + role);
        }
    }
}
