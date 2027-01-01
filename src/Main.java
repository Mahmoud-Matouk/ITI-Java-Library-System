
import java.util.NoSuchElementException;

public class Main {

    public static void main(String[] args) {
        try {
            Database.init();

            if (UserDao.count() == 0) {
                FirstMenu.createFirstAdmin();
            }

            while (true) {
                boolean keepRunning;
                if (!Auth.check()) {
                    keepRunning = FirstMenu.run();
                } else {
                    switch (Auth.getCurrentUser().getRole()) {
                        case CUSTOMER:
                            keepRunning = CustomerMenu.run();
                            break;
                        case LIBRARIAN:
                            keepRunning = LibrarianMenu.run();
                            break;
                        case ADMIN:
                            keepRunning = AdminMenu.run();
                            break;
                        default:
                            keepRunning = false;
                    }
                }
                if (!keepRunning) {
                    break;
                }
            }
            System.out.println("Goodbye.");
        } catch (CustomException e) {
            System.err.println("Startup failed: " + e.getMessage());
            System.exit(1);
        }
    }
}
