
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Pattern;

class InputClosedException extends RuntimeException {

    InputClosedException() {
        super("Input closed.");
    }
}

final class Input {

    private static final Scanner SCANNER = new Scanner(System.in);
    private static final Pattern INTEGER = Pattern.compile("^-?[0-9]+$");
    private static final Pattern DECIMAL = Pattern.compile("^-?[0-9]+(\\.[0-9]+)?$");

    private Input() {
    }

    static String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!SCANNER.hasNextLine()) {
            throw new InputClosedException();
        }
        return SCANNER.nextLine();
    }

    static int readInt(String prompt) {
        return readInt(prompt, "Please type a number from the menu.");
    }

    static int readInt(String prompt, String errorMessage) {
        while (true) {
            String raw = readLine(prompt).trim();
            if (INTEGER.matcher(raw).matches()) {
                try {
                    return Integer.parseInt(raw);
                } catch (NumberFormatException ignored) {
                }
            }
            System.out.println(errorMessage);
        }
    }

    static BigDecimal readDecimal(String prompt) {
        while (true) {
            String raw = readLine(prompt).trim();
            if (DECIMAL.matcher(raw).matches()) {
                try {
                    return new BigDecimal(raw);
                } catch (NumberFormatException ignored) {
                }
            }
            System.out.println("Please type a valid number (English digits only).");
        }
    }
}

final class Screen {

    private static final boolean INTERACTIVE = System.console() != null;
    private static final boolean WINDOWS
            = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");

    private Screen() {
    }

    static void clear() {
        if (!INTERACTIVE) {
            return;
        }
        try {
            if (WINDOWS) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void pause() {
        if (INTERACTIVE) {
            Input.readLine("\nPress Enter to continue...");
        }
    }
}

final class Formats {

    private Formats() {
    }

    static String money(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString() + " EGP";
    }

    static void printItems(List<ItemView> items) {
        if (items.isEmpty()) {
            System.out.println("No items found.");
            return;
        }
        System.out.printf("%-5s %-35s %-10s %-8s %-10s%n", "ID", "Title", "Type", "Copies", "Available");
        System.out.println("-".repeat(72));
        for (ItemView view : items) {
            Item item = view.getItem();
            System.out.printf("%-5d %-35.35s %-10.10s %-8d %-10d%n",
                    item.getId(), item.getTitle(), item.getType().getLabel(),
                    view.getTotalCopies(), view.getAvailableCopies());
        }
    }

    static void printUsers(List<User> users) {
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        System.out.printf("%-5s %-22s %-15s %-18s %-10s %-8s%n",
                "ID", "Name", "Phone", "Username", "Role", "Status");
        System.out.println("-".repeat(84));
        for (User user : users) {
            System.out.printf("%-5d %-22.22s %-15.15s %-18.18s %-10.10s %-8s%n",
                    user.getId(), user.getName(), user.getPhone(), user.getUsername(),
                    user.getRole().getLabel(), user.isActive() ? "Active" : "Inactive");
        }
    }

    static void printLoans(List<LoanView> loans) {
        if (loans.isEmpty()) {
            System.out.println("No borrowed items.");
            return;
        }
        System.out.printf("%-5s %-35s %-10s %-12s %-12s%n", "ID", "Title", "Type", "Borrowed", "Due");
        System.out.println("-".repeat(78));
        for (LoanView loan : loans) {
            System.out.printf("%-5d %-35.35s %-10.10s %-12s %-12s%n",
                    loan.getItemId(), loan.getItemTitle(), loan.getItemType().getLabel(),
                    loan.getBorrowDate(), loan.getDueDate());
        }
    }

    static void printLateItems(List<LateItemView> lateItems) {
        if (lateItems.isEmpty()) {
            System.out.println("No late items.");
            return;
        }
        System.out.printf("%-22s %-35s %-12s %-10s%n", "Customer", "Item", "Due Date", "Days Late");
        System.out.println("-".repeat(82));
        for (LateItemView item : lateItems) {
            System.out.printf("%-22.22s %-35.35s %-12s %-10d%n",
                    item.getCustomerName(), item.getItemTitle(), item.getDueDate(), item.getDaysLate());
        }
    }

    static void printRules(List<ItemTypeRule> rules) {
        System.out.printf("%-5s %-10s %-14s %-12s%n", "No.", "Type", "Loan (days)", "Daily fine");
        System.out.println("-".repeat(46));
        int number = 1;
        for (ItemTypeRule rule : rules) {
            System.out.printf("%-5d %-10.10s %-14d %-12s%n",
                    number++, rule.getType().getLabel(), rule.getLoanPeriodDays(), money(rule.getDailyFine()));
        }
    }

    static void printReturnResult(ReturnResult result) {
        System.out.println("\"" + result.getItemTitle() + "\" (" + result.getItemType().getLabel()
                + ") returned by " + result.getCustomerName() + " on " + result.getReturnDate() + ".");
        if (result.getLateDays() == 0) {
            System.out.println("  Returned on time. No fine.");
        } else {
            System.out.println("  Late by " + result.getLateDays() + " day(s). Fine: " + money(result.getFine()));
        }
    }
}

final class Prompts {

    private Prompts() {
    }

    static ItemType readItemType() {
        while (true) {
            System.out.println("Type: 1. Book  2. Magazine  3. DVD");
            int choice = Input.readInt("Type: ");
            switch (choice) {
                case 1:
                    return ItemType.BOOK;
                case 2:
                    return ItemType.MAGAZINE;
                case 3:
                    return ItemType.DVD;
                default:
                    System.out.println("Please choose 1, 2 or 3.");
            }
        }
    }

    static void searchByTitle() {
        String query = Input.readLine("Title contains: ");
        List<ItemView> results = ItemService.searchByTitle(query);
        if (results.isEmpty()) {
            System.out.println("No items match \"" + query.trim() + "\".");
        } else {
            Formats.printItems(results);
        }
    }

    static void changePassword() {
        String oldPassword = Input.readLine("Current password: ");
        String newPassword = Input.readLine("New password: ");
        UserService.changeOwnPassword(oldPassword, newPassword);
        System.out.println("Password changed successfully.");
    }
}

final class FirstMenu {

    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static int failedLoginAttempts = 0;

    private FirstMenu() {
    }

    static void createFirstAdmin() {
        Screen.clear();
        System.out.println();
        System.out.println("===== FIRST-TIME SETUP =====");
        System.out.println("No users exist yet. Please create the first administrator.");
        while (true) {
            try {
                String name = Input.readLine("Name: ");
                String phone = Input.readLine("Phone: ");
                String username = Input.readLine("Username: ");
                String password = Input.readLine("Password: ");
                int id = UserService.createFirstAdmin(name, phone, username, password);
                System.out.println("Administrator '" + username.trim() + "' created (id " + id + ").");
                Screen.pause();
                return;
            } catch (LibraryException e) {
                System.out.println(e.getMessage());
                System.out.println("Please try again.");
            }
        }
    }

    static boolean run() {
        while (true) {
            Screen.clear();
            System.out.println();
            System.out.println("===== LIBRARY =====");
            System.out.println("1. Log in");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            int choice = Input.readInt("Choose: ");
            switch (choice) {
                case 1:
                    if (handleLogin()) {
                        Screen.pause();
                        return true;
                    }
                    if (failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
                        return false;
                    }
                    Screen.pause();
                    break;
                case 2:
                    handleRegister();
                    Screen.pause();
                    break;
                case 3:
                    return false;
                default:
                    System.out.println("Please choose a number from the menu.");
                    Screen.pause();
            }
        }
    }

    private static boolean handleLogin() {
        String username = Input.readLine("Username: ");
        String password = Input.readLine("Password: ");
        try {
            Auth.login(username, password);
            failedLoginAttempts = 0;
            System.out.println("Login successful.");
            return true;
        } catch (AuthenticationException e) {
            failedLoginAttempts++;
            System.out.println(e.getMessage());
            if (failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
                System.out.println("Too many failed login attempts. The program will now close.");
            } else {
                System.out.println("Failed attempts in a row: " + failedLoginAttempts + " of " + MAX_FAILED_ATTEMPTS + ".");
            }
            return false;
        } catch (LibraryException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }

    private static void handleRegister() {
        try {
            String name = Input.readLine("Name: ");
            String phone = Input.readLine("Phone: ");
            String username = Input.readLine("Username: ");
            String password = Input.readLine("Password: ");
            UserService.register(name, phone, username, password);
            System.out.println("Registration successful. You can now log in.");
        } catch (LibraryException e) {
            System.out.println(e.getMessage());
        }
    }
}

final class CustomerMenu {

    private CustomerMenu() {
    }

    static boolean run() {
        while (true) {
            User user = Auth.getCurrentUser();
            Screen.clear();
            System.out.println();
            System.out.println("===== Welcome, " + user.getName() + " (" + user.getRole().getLabel() + ") =====");
            System.out.println();
            System.out.println("1. Show all items");
            System.out.println("2. Search by title");
            System.out.println("3. Borrow an item");
            System.out.println("4. My items");
            System.out.println("5. Change password");
            System.out.println("6. Log out");
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 2:
                        Prompts.searchByTitle();
                        break;
                    case 3:
                        borrowItem();
                        break;
                    case 4:
                        Formats.printLoans(LoanService.myItems());
                        break;
                    case 5:
                        Prompts.changePassword();
                        break;
                    case 6:
                        Auth.logout();
                        System.out.println("Logged out.");
                        Screen.pause();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (LibraryException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }

    private static void borrowItem() {
        Formats.printItems(ItemService.showAll());
        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
        LoanView loan = LoanService.borrow(itemId);
        System.out.println("Borrowed \"" + loan.getItemTitle() + "\" on " + loan.getBorrowDate()
                + ". Return it by " + loan.getDueDate() + ".");
    }
}

final class LibrarianMenu {

    private LibrarianMenu() {
    }

    static boolean run() {
        while (true) {
            User user = Auth.getCurrentUser();
            Screen.clear();
            System.out.println();
            System.out.println("===== Welcome, " + user.getName() + " (" + user.getRole().getLabel() + ") =====");
            System.out.println();
            System.out.println("Items");
            System.out.println("  1. Show all items");
            System.out.println("  2. Search by title");
            System.out.println("  3. Add an item");
            System.out.println("  4. Remove an item");
            System.out.println("Loans");
            System.out.println("  5. Return an item");
            System.out.println("  6. Return all items of a customer");
            System.out.println("  7. Show a customer's items");
            System.out.println("  8. Late items");
            System.out.println("  9. Report");
            System.out.println("Account");
            System.out.println(" 10. Change password");
            System.out.println(" 11. Log out");
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 2:
                        Prompts.searchByTitle();
                        break;
                    case 3:
                        addItem();
                        break;
                    case 4:
                        removeItem();
                        break;
                    case 5:
                        returnItem();
                        break;
                    case 6:
                        returnAll();
                        break;
                    case 7:
                        showCustomerItems();
                        break;
                    case 8:
                        Formats.printLateItems(LoanService.lateItems());
                        break;
                    case 9:
                        showReport();
                        break;
                    case 10:
                        Prompts.changePassword();
                        break;
                    case 11:
                        Auth.logout();
                        System.out.println("Logged out.");
                        Screen.pause();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (LibraryException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }

    private static void addItem() {
        String title = Input.readLine("Title: ");
        ItemType type = Prompts.readItemType();
        int copies = Input.readInt("Number of copies: ", "Please type a valid number of copies.");
        int id = ItemService.addItem(title, type, copies);
        System.out.println("Added \"" + title.trim() + "\" (" + type.getLabel() + ") with "
                + copies + " copies. Item id: " + id + ".");
    }

    private static void removeItem() {
        Formats.printItems(ItemService.showAll());
        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
        ItemService.removeItem(itemId);
        System.out.println("Item " + itemId + " removed.");
    }

    private static void returnItem() {
        String username = Input.readLine("Customer username: ");
        List<LoanView> items = LoanService.customerItems(username);
        if (items.isEmpty()) {
            System.out.println("Customer '" + username.trim() + "' has no borrowed items.");
            return;
        }
        Formats.printLoans(items);
        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
        ReturnResult result = LoanService.returnItem(username, itemId);
        Formats.printReturnResult(result);
    }

    private static void returnAll() {
        String username = Input.readLine("Customer username: ");
        List<ReturnResult> results = LoanService.returnAll(username);
        BigDecimal totalFine = BigDecimal.ZERO;
        for (ReturnResult result : results) {
            Formats.printReturnResult(result);
            totalFine = totalFine.add(result.getFine());
        }
        System.out.println("Returned " + results.size() + " item(s). Total fine: " + Formats.money(totalFine) + ".");
    }

    private static void showCustomerItems() {
        String username = Input.readLine("Customer username: ");
        List<LoanView> items = LoanService.customerItems(username);
        if (items.isEmpty()) {
            System.out.println("Customer '" + username.trim() + "' has no borrowed items.");
        } else {
            Formats.printLoans(items);
        }
    }

    private static void showReport() {
        LibraryReport report = ReportService.generate();
        System.out.println();
        System.out.println("===== LIBRARY REPORT =====");
        System.out.println("Number of items by type:");
        for (Map.Entry<ItemType, Long> entry : report.getItemsPerType().entrySet()) {
            System.out.printf("  %-10s %d%n", entry.getKey().getLabel() + ":", entry.getValue());
        }
        System.out.println("Three most borrowed items:");
        List<LibraryReport.TopItem> topItems = report.getTopBorrowed();
        if (topItems.isEmpty()) {
            System.out.println("  No loans yet.");
        } else {
            int number = 1;
            for (LibraryReport.TopItem top : topItems) {
                System.out.printf("  %d. %s (%s) - %d loan(s)%n",
                        number++, top.getTitle(), top.getType().getLabel(), top.getBorrowCount());
            }
        }
        System.out.println("Total fines: " + Formats.money(report.getTotalFines()));
    }
}

final class AdminMenu {

    private AdminMenu() {
    }

    static boolean run() {
        while (true) {
            User user = Auth.getCurrentUser();
            Screen.clear();
            System.out.println();
            System.out.println("===== Welcome, " + user.getName() + " (" + user.getRole().getLabel() + ") =====");
            System.out.println();
            System.out.println("Users");
            System.out.println("  1. Show all users");
            System.out.println("  2. Search user by name");
            System.out.println("  3. Add a librarian");
            System.out.println("  4. Add an admin");
            System.out.println("  5. Deactivate a user");
            System.out.println("  6. Activate a user");
            System.out.println("  7. Reset a user's password");
            System.out.println("Items");
            System.out.println("  8. Show all items");
            System.out.println("  9. Search by title");
            System.out.println(" 10. Change loan period and fine");
            System.out.println("Account");
            System.out.println(" 11. Change password");
            System.out.println(" 12. Log out");
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printUsers(UserService.listUsers());
                        break;
                    case 2:
                        searchUserByName();
                        break;
                    case 3:
                        addStaff(Role.LIBRARIAN);
                        break;
                    case 4:
                        addStaff(Role.ADMIN);
                        break;
                    case 5:
                        setActive(false);
                        break;
                    case 6:
                        setActive(true);
                        break;
                    case 7:
                        resetPassword();
                        break;
                    case 8:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 9:
                        Prompts.searchByTitle();
                        break;
                    case 10:
                        changeRules();
                        break;
                    case 11:
                        Prompts.changePassword();
                        break;
                    case 12:
                        Auth.logout();
                        System.out.println("Logged out.");
                        Screen.pause();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (LibraryException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }

    private static void searchUserByName() {
        String part = Input.readLine("Name contains: ");
        List<User> users = UserService.searchByName(part);
        if (users.isEmpty()) {
            System.out.println("No users match \"" + part.trim() + "\".");
        } else {
            Formats.printUsers(users);
        }
    }

    private static void addStaff(Role role) {
        System.out.println("Add a new " + role.getLabel().toLowerCase() + ":");
        String name = Input.readLine("Name: ");
        String phone = Input.readLine("Phone: ");
        String username = Input.readLine("Username: ");
        String password = Input.readLine("First password: ");
        int id = UserService.addStaff(role, name, phone, username, password);
        System.out.println(role.getLabel() + " '" + username.trim() + "' created (id " + id + ").");
    }

    private static void setActive(boolean active) {
        Formats.printUsers(UserService.listUsers());
        int userId = Input.readInt("User id: ", "Please type a valid user id.");
        UserService.setActive(userId, active);
        System.out.println("User " + userId + (active ? " activated." : " deactivated."));
    }

    private static void resetPassword() {
        Formats.printUsers(UserService.listUsers());
        int userId = Input.readInt("User id: ", "Please type a valid user id.");
        String newPassword = Input.readLine("New password: ");
        UserService.resetPassword(userId, newPassword);
        System.out.println("Password reset for user " + userId + ".");
    }

    private static void changeRules() {
        Formats.printRules(ItemService.getRules());
        ItemType type = Prompts.readItemType();
        int loanPeriodDays = Input.readInt("Loan period (days): ", "Please type a valid number of days.");
        BigDecimal dailyFine = Input.readDecimal("Daily fine (EGP): ");
        ItemService.changeRules(type, loanPeriodDays, dailyFine);
        System.out.println("Loan rules updated for " + type.getLabel() + ".");
    }
}
