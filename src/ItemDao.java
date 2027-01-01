
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

final class ItemDao {

    private ItemDao() {
    }

    static List<Item> findAll() {
        String sql = "SELECT id, title, type, total_copies FROM items ORDER BY id";
        List<Item> items = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new Item(
                        rs.getInt("id"),
                        rs.getString("title"),
                        ItemType.valueOf(rs.getString("type")),
                        rs.getInt("total_copies")));
            }
            return items;
        } catch (SQLException e) {
            throw new CustomException("Could not load items.", e);
        }
    }

    static Optional<Item> findById(int id) {
        return findAll().stream().filter(item -> item.getId() == id).findFirst();
    }

    static List<ItemTypeRule> findAllRules() {
        String sql = "SELECT type, loan_period_days, daily_fine FROM item_types";
        List<ItemTypeRule> rules = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rules.add(new ItemTypeRule(
                        ItemType.valueOf(rs.getString("type")),
                        rs.getInt("loan_period_days"),
                        rs.getDouble("daily_fine")));
            }
        } catch (SQLException e) {
            throw new CustomException("Could not load item type rules.", e);
        }
        return rules.stream()
                .sorted(Comparator.comparingInt(rule -> rule.getType().ordinal()))
                .collect(Collectors.toList());
    }

    static Optional<ItemTypeRule> findRule(ItemType type) {
        return findAllRules().stream().filter(rule -> rule.getType() == type).findFirst();
    }

    static int insertItem(String title, ItemType type, int totalCopies) {
        String sql = "INSERT INTO items (title, type, total_copies) VALUES (?, ?, ?)";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, type.name());
            ps.setInt(3, totalCopies);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new CustomException("Item was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            throw new CustomException("Could not add the item.", e);
        }
    }

    static void deleteItem(int id) {
        String sql = "DELETE FROM items WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CustomException("Could not remove item " + id + ".", e);
        }
    }

    static void updateRule(ItemType type, int loanPeriodDays, double dailyFine) {
        String sql = "UPDATE item_types SET loan_period_days = ?, daily_fine = ? WHERE type = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, loanPeriodDays);
            ps.setDouble(2, dailyFine);
            ps.setString(3, type.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new CustomException("Could not update the rules for " + type + ".", e);
        }
    }
}
