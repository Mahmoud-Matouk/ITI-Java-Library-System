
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

    static List<User> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY id";
        List<User> users = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("username"),
                        rs.getString("password"),
                        Role.valueOf(rs.getString("role")),
                        rs.getBoolean("active")));
            }
            return users;
        } catch (SQLException e) {
            throw new CustomException("Could not load users.", e);
        }
    }

    static Optional<User> findById(int id) {
        return findAll().stream().filter(user -> user.getId() == id).findFirst();
    }

    static Optional<User> findByUsername(String username) {
        return findAll().stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    static boolean usernameExists(String username) {
        return findAll().stream().anyMatch(user -> user.getUsername().equalsIgnoreCase(username));
    }

    static boolean phoneExists(String phone) {
        return findAll().stream().anyMatch(user -> user.getPhone().equals(phone));
    }

    static int count() {
        return findAll().size();
    }

    static int insert(String name, String phone, String username, String password, Role role, boolean active) {
        String sql = "INSERT INTO users (name, phone, username, `password`, role, active) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, username);
            ps.setString(4, password);
            ps.setString(5, role.name());
            ps.setBoolean(6, active);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new CustomException("User was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            throw new CustomException("Could not create the user.", e);
        }
    }

    static void updatePassword(int userId, String password) {
        String sql = "UPDATE users SET `password` = ? WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CustomException("Could not update the password.", e);
        }
    }

    static void updateActive(int userId, boolean active) {
        String sql = "UPDATE users SET active = ? WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CustomException("Could not update the user's status.", e);
        }
    }
}
