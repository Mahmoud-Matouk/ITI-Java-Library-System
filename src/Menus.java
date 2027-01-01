
import java.util.List;
import java.util.Map;

final class FirstMenu {

    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final List<String> OPTIONS = List.of("Log in", "Register");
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
            } catch (CustomException e) {
                System.out.println(e.getMessage());
                System.out.println("Please try again.");
            }
        }
    }

    static boolean run() {
        while (true) {
            Screen.clear();
            Formats.printTitle("LIBRARY");
            Formats.printMenu(OPTIONS, "Exit");
            int choice = Input.readInt("Choose: ");
            switch (choice) {
                case 1:
                    try {
                        String username = Input.readLine("Username: ");
                        String password = Input.readLine("Password: ");
                        Auth.login(username, password);
                        failedLoginAttempts = 0;
                        System.out.println("Login successful.");
                        Screen.pause();
                        return true;
                    } catch (CustomException e) {
                        failedLoginAttempts++;
                        System.out.println(e.getMessage());
                        if (failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
                            System.out.println("Too many failed login attempts. The program will now close.");
                            return false;
                        }
                        System.out.println("Failed attempts in a row: " + failedLoginAttempts + " of " + MAX_FAILED_ATTEMPTS + ".");
                        Screen.pause();
                    }
                    break;
                case 2:
                    try {
                        String name = Input.readLine("Name: ");
                        String phone = Input.readLine("Phone: ");
                        String username = Input.readLine("Username: ");
                        String password = Input.readLine("Password: ");
                        UserService.register(name, phone, username, password);
                        System.out.println("Registration successful. You can now log in.");
                    } catch (CustomException e) {
                        System.out.println(e.getMessage());
                    }
                    Screen.pause();
                    break;
                case 0:
                    return false;
                default:
                    System.out.println("Please choose a number from the menu.");
                    Screen.pause();
            }
        }
    }
}

final class CustomerMenu {

    private static final List<String> OPTIONS = List.of(
            "Show all items",
            "Search by title",
            "Borrow an item",
            "My items",
            "Change password");

    private CustomerMenu() {
    }

    static boolean run() {
        while (true) {
            Formats.welcome(Auth.getCurrentUser(), OPTIONS);
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 2:
                        Prompts.searchByTitle();
                        break;
                    case 3: {
                        Formats.printItems(ItemService.showAll());
                        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
                        LoanView loan = LoanService.borrow(itemId);
                        System.out.println("Borrowed \"" + loan.getItemTitle() + "\" on " + loan.getBorrowDate()
                                + ". Return it by " + loan.getDueDate() + ".");
                        break;
                    }
                    case 4:
                        Formats.printLoans(LoanService.myItems());
                        break;
                    case 5:
                        Prompts.changePassword();
                        break;
                    case 0:
                        Prompts.logout();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (CustomException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }
}

final class LibrarianMenu {

    private static final List<String> OPTIONS = List.of(
            "Show all items",
            "Search by title",
            "Add an item",
            "Remove an item",
            "Return an item",
            "Return all items of a customer",
            "Show a customer's items",
            "Late items",
            "Report",
            "Change password");

    private LibrarianMenu() {
    }

    static boolean run() {
        while (true) {
            Formats.welcome(Auth.getCurrentUser(), OPTIONS);
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 2:
                        Prompts.searchByTitle();
                        break;
                    case 3: {
                        String title = Input.readLine("Title: ");
                        ItemType type = Prompts.readItemType();
                        int copies = Input.readInt("Number of copies: ", "Please type a valid number of copies.");
                        int id = ItemService.addItem(title, type, copies);
                        System.out.println("Added \"" + title.trim() + "\" (" + type.getLabel() + ") with "
                                + copies + " copies. Item id: " + id + ".");
                        break;
                    }
                    case 4: {
                        Formats.printItems(ItemService.showAll());
                        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
                        ItemService.removeItem(itemId);
                        System.out.println("Item " + itemId + " removed.");
                        break;
                    }
                    case 5: {
                        String username = Input.readLine("Customer username: ");
                        List<LoanView> items = LoanService.customerItems(username);
                        if (items.isEmpty()) {
                            System.out.println("Customer '" + username.trim() + "' has no borrowed items.");
                            break;
                        }
                        Formats.printLoans(items);
                        int itemId = Input.readInt("Item id: ", "Please type a valid item id.");
                        Formats.printReturnResult(LoanService.returnItem(username, itemId));
                        break;
                    }
                    case 6: {
                        String username = Input.readLine("Customer username: ");
                        List<ReturnResult> results = LoanService.returnAll(username);
                        double totalFine = 0;
                        for (ReturnResult result : results) {
                            Formats.printReturnResult(result);
                            totalFine += result.getFine();
                        }
                        System.out.println("Returned " + results.size() + " item(s). Total fine: " + Formats.money(totalFine) + ".");
                        break;
                    }
                    case 7: {
                        String username = Input.readLine("Customer username: ");
                        List<LoanView> items = LoanService.customerItems(username);
                        if (items.isEmpty()) {
                            System.out.println("Customer '" + username.trim() + "' has no borrowed items.");
                        } else {
                            Formats.printLoans(items);
                        }
                        break;
                    }
                    case 8:
                        Formats.printLateItems(LoanService.lateItems());
                        break;
                    case 9: {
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
                        break;
                    }
                    case 10:
                        Prompts.changePassword();
                        break;
                    case 0:
                        Prompts.logout();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (CustomException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }
}

final class AdminMenu {

    private static final List<String> OPTIONS = List.of(
            "Show all users",
            "Search user by name",
            "Add a librarian",
            "Add an admin",
            "Deactivate a user",
            "Activate a user",
            "Reset a user's password",
            "Show all items",
            "Search by title",
            "Change loan period and fine",
            "Change password");

    private AdminMenu() {
    }

    static boolean run() {
        while (true) {
            Formats.welcome(Auth.getCurrentUser(), OPTIONS);
            int choice = Input.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1:
                        Formats.printUsers(UserService.listUsers());
                        break;
                    case 2: {
                        String part = Input.readLine("Name contains: ");
                        List<User> users = UserService.searchByName(part);
                        if (users.isEmpty()) {
                            System.out.println("No users match \"" + part.trim() + "\".");
                        } else {
                            Formats.printUsers(users);
                        }
                        break;
                    }
                    case 3:
                    case 4: {
                        Role role = choice == 3 ? Role.LIBRARIAN : Role.ADMIN;
                        System.out.println("Add a new " + role.getLabel().toLowerCase() + ":");
                        String name = Input.readLine("Name: ");
                        String phone = Input.readLine("Phone: ");
                        String username = Input.readLine("Username: ");
                        String password = Input.readLine("Password: ");
                        int id = UserService.addStaff(role, name, phone, username, password);
                        System.out.println(role.getLabel() + " '" + username.trim() + "' created (id " + id + ").");
                        break;
                    }
                    case 5:
                    case 6: {
                        boolean activate = choice == 6;
                        Formats.printUsers(UserService.listUsers());
                        int userId = Input.readInt("User id: ", "Please type a valid user id.");
                        UserService.setActive(userId, activate);
                        System.out.println("User " + userId + (activate ? " activated." : " deactivated."));
                        break;
                    }
                    case 7: {
                        Formats.printUsers(UserService.listUsers());
                        int userId = Input.readInt("User id: ", "Please type a valid user id.");
                        String newPassword = Input.readLine("New password: ");
                        UserService.resetPassword(userId, newPassword);
                        System.out.println("Password reset for user " + userId + ".");
                        break;
                    }
                    case 8:
                        Formats.printItems(ItemService.showAll());
                        break;
                    case 9:
                        Prompts.searchByTitle();
                        break;
                    case 10: {
                        Formats.printRules(ItemService.getRules());
                        ItemType type = Prompts.readItemType();
                        int loanPeriodDays = Input.readInt("Loan period (days): ", "Please type a valid number of days.");
                        double dailyFine = Input.readDouble("Daily fine (EGP): ");
                        ItemService.changeRules(type, loanPeriodDays, dailyFine);
                        System.out.println("Loan rules updated for " + type.getLabel() + ".");
                        break;
                    }
                    case 11:
                        Prompts.changePassword();
                        break;
                    case 0:
                        Prompts.logout();
                        return true;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (CustomException e) {
                System.out.println(e.getMessage());
            }
            Screen.pause();
        }
    }
}
