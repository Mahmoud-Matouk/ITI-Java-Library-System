import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class ItemDao {

    private static final String AVAILABILITY_SELECT
            = "SELECT i.id, i.title, i.type, i.total_copies, "
            + "i.total_copies - COUNT(l.id) AS available_copies "
            + "FROM items i "
            + "LEFT JOIN loans l ON l.item_id = i.id AND l.return_date IS NULL ";

    private static final String AVAILABILITY_GROUP
            = " GROUP BY i.id, i.title, i.type, i.total_copies ";

    private ItemDao() {
    }

    static List<ItemView> findAllWithAvailability() {
        String sql = AVAILABILITY_SELECT + AVAILABILITY_GROUP + " ORDER BY i.id";
        List<ItemView> items = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(mapItemView(rs));
            }
            return items;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load items.", e);
        }
    }

    static Optional<ItemView> findByIdWithAvailability(int id) {
        String sql = AVAILABILITY_SELECT + "WHERE i.id = ? " + AVAILABILITY_GROUP;
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapItemView(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load item " + id + ".", e);
        }
    }

    static int insertItem(String title, ItemType type, int totalCopies) {
        String sql = "INSERT INTO items (title, type, total_copies) VALUES (?, ?, ?)";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, type.name());
            ps.setInt(3, totalCopies);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new DataAccessException("Item was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not add the item.", e);
        }
    }

    static void deleteItem(int id) {
        String sql = "DELETE FROM items WHERE id = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not remove item " + id + ".", e);
        }
    }

    static List<ItemTypeRule> findRules() {
        String sql = "SELECT type, loan_period_days, daily_fine FROM item_types "
                + "ORDER BY FIELD(type, 'BOOK', 'MAGAZINE', 'DVD')";
        List<ItemTypeRule> rules = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rules.add(mapRule(rs));
            }
            return rules;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load item type rules.", e);
        }
    }

    static Optional<ItemTypeRule> findRule(ItemType type) {
        String sql = "SELECT type, loan_period_days, daily_fine FROM item_types WHERE type = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRule(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the rules for " + type + ".", e);
        }
    }

    static void updateRule(ItemType type, int loanPeriodDays, BigDecimal dailyFine) {
        String sql = "UPDATE item_types SET loan_period_days = ?, daily_fine = ? WHERE type = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, loanPeriodDays);
            ps.setBigDecimal(2, dailyFine);
            ps.setString(3, type.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the rules for " + type + ".", e);
        }
    }

    private static ItemView mapItemView(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String title = rs.getString("title");
        int totalCopies = rs.getInt("total_copies");
        int availableCopies = rs.getInt("available_copies");
        ItemType type;
        try {
            type = ItemType.valueOf(rs.getString("type"));
        } catch (IllegalArgumentException e) {
            throw new DataAccessException("Unknown item type in the database.", e);
        }
        Item item;
        switch (type) {
            case BOOK:
                item = new Book(id, title, totalCopies);
                break;
            case MAGAZINE:
                item = new Magazine(id, title, totalCopies);
                break;
            case DVD:
                item = new Dvd(id, title, totalCopies);
                break;
            default:
                throw new DataAccessException("Unknown item type in the database: " + type);
        }
        return new ItemView(item, availableCopies);
    }

    private static ItemTypeRule mapRule(ResultSet rs) throws SQLException {
        ItemType type;
        try {
            type = ItemType.valueOf(rs.getString("type"));
        } catch (IllegalArgumentException e) {
            throw new DataAccessException("Unknown item type in the database.", e);
        }
        return new ItemTypeRule(type, rs.getInt("loan_period_days"), rs.getBigDecimal("daily_fine"));
    }
}
