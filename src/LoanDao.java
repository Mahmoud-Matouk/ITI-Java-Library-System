import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class LoanDao {

    private static final String VIEW_SELECT
            = "SELECT l.id AS loan_id, l.user_id, u.name AS customer_name, l.item_id, "
            + "i.title AS item_title, i.type AS item_type, l.borrow_date, l.due_date "
            + "FROM loans l "
            + "JOIN users u ON u.id = l.user_id "
            + "JOIN items i ON i.id = l.item_id ";

    private LoanDao() {
    }

    static int insertLoan(int userId, int itemId, LocalDate borrowDate, LocalDate dueDate) {
        String sql = "INSERT INTO loans (user_id, item_id, borrow_date, due_date, return_date, fine) "
                + "VALUES (?, ?, ?, ?, NULL, 0.00)";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, itemId);
            ps.setObject(3, borrowDate);
            ps.setObject(4, dueDate);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new DataAccessException("Loan was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the loan.", e);
        }
    }

    static List<LoanView> findActiveByUser(int userId) {
        String sql = VIEW_SELECT + "WHERE l.user_id = ? AND l.return_date IS NULL ORDER BY l.due_date, l.id";
        List<LoanView> loans = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    loans.add(mapLoanView(rs));
                }
            }
            return loans;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the customer's loans.", e);
        }
    }

    static Optional<LoanView> findActiveByUserAndItem(int userId, int itemId) {
        String sql = VIEW_SELECT + "WHERE l.user_id = ? AND l.item_id = ? AND l.return_date IS NULL";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapLoanView(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the loan.", e);
        }
    }

    static List<LoanView> findOverdue(LocalDate today) {
        String sql = VIEW_SELECT + "WHERE l.return_date IS NULL AND l.due_date < ? ORDER BY l.due_date, l.id";
        List<LoanView> loans = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, today);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    loans.add(mapLoanView(rs));
                }
            }
            return loans;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load late items.", e);
        }
    }

    static int countActiveByUser(int userId) {
        String sql = "SELECT COUNT(*) FROM loans WHERE user_id = ? AND return_date IS NULL";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not count active loans.", e);
        }
    }

    static boolean hasOverdueByUser(int userId, LocalDate today) {
        String sql = "SELECT 1 FROM loans WHERE user_id = ? AND return_date IS NULL AND due_date < ? LIMIT 1";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setObject(2, today);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check overdue loans.", e);
        }
    }

    static boolean existsByItem(int itemId) {
        String sql = "SELECT 1 FROM loans WHERE item_id = ? LIMIT 1";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the item's loan history.", e);
        }
    }

    static boolean markReturned(Connection conn, int loanId, LocalDate returnDate, BigDecimal fine) throws SQLException {
        String sql = "UPDATE loans SET return_date = ?, fine = ? WHERE id = ? AND return_date IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, returnDate);
            ps.setBigDecimal(2, fine);
            ps.setInt(3, loanId);
            return ps.executeUpdate() == 1;
        }
    }

    static boolean markReturned(int loanId, LocalDate returnDate, BigDecimal fine) {
        try (Connection conn = Database.getConnection()) {
            return markReturned(conn, loanId, returnDate, fine);
        } catch (SQLException e) {
            throw new DataAccessException("Could not record the return.", e);
        }
    }

    static List<Loan> findAll() {
        String sql = "SELECT id, user_id, item_id, borrow_date, due_date, return_date, fine FROM loans ORDER BY id";
        List<Loan> loans = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                loans.add(new Loan(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("item_id"),
                        rs.getObject("borrow_date", LocalDate.class),
                        rs.getObject("due_date", LocalDate.class),
                        rs.getObject("return_date", LocalDate.class),
                        rs.getBigDecimal("fine")));
            }
            return loans;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load loans.", e);
        }
    }

    private static LoanView mapLoanView(ResultSet rs) throws SQLException {
        ItemType type;
        try {
            type = ItemType.valueOf(rs.getString("item_type"));
        } catch (IllegalArgumentException e) {
            throw new DataAccessException("Unknown item type in the database.", e);
        }
        return new LoanView(
                rs.getInt("loan_id"),
                rs.getInt("user_id"),
                rs.getString("customer_name"),
                rs.getInt("item_id"),
                rs.getString("item_title"),
                type,
                rs.getObject("borrow_date", LocalDate.class),
                rs.getObject("due_date", LocalDate.class));
    }
}
