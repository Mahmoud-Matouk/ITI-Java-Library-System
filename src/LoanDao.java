
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class LoanDao {

    private LoanDao() {
    }

    static List<Loan> findAll() {
        String sql = "SELECT id, user_id, item_id, borrow_date, due_date, return_date, fine FROM loans ORDER BY id";
        List<Loan> loans = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                loans.add(new Loan(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getInt("item_id"),
                        rs.getObject("borrow_date", LocalDate.class),
                        rs.getObject("due_date", LocalDate.class),
                        rs.getObject("return_date", LocalDate.class),
                        rs.getDouble("fine")));
            }
            return loans;
        } catch (SQLException e) {
            throw new CustomException("Could not load loans.", e);
        }
    }

    static int insertLoan(int userId, int itemId, LocalDate borrowDate, LocalDate dueDate) {
        String sql = "INSERT INTO loans (user_id, item_id, borrow_date, due_date, return_date, fine) "
                + "VALUES (?, ?, ?, ?, NULL, 0.00)";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, itemId);
            ps.setObject(3, borrowDate);
            ps.setObject(4, dueDate);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new CustomException("Loan was inserted but no id was returned.");
            }
        } catch (SQLException e) {
            throw new CustomException("Could not save the loan.", e);
        }
    }

    static boolean markReturned(int loanId, LocalDate returnDate, double fine) {
        String sql = "UPDATE loans SET return_date = ?, fine = ? WHERE id = ? AND return_date IS NULL";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setObject(1, returnDate);
            ps.setDouble(2, fine);
            ps.setInt(3, loanId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new CustomException("Could not record the return.", e);
        }
    }
}
