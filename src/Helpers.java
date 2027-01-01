
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

final class Input {

    private static final Scanner SCANNER = new Scanner(System.in);

    private Input() {
    }

    static String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        return SCANNER.nextLine();
    }

    static int readInt(String prompt) {
        return readInt(prompt, "Please type a number from the menu.");
    }

    static int readInt(String prompt, String errorMessage) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt).trim());
            } catch (NumberFormatException e) {
                System.out.println(errorMessage);
            }
        }
    }

    static double readDouble(String prompt) {
        while (true) {
            try {
                double value = Double.parseDouble(readLine(prompt).trim());
                if (Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("Please type a valid number.");
        }
    }
}

final class Screen {

    private static final boolean INTERACTIVE = System.console() != null;

    private Screen() {
    }

    static void clear() {
        if (!INTERACTIVE) {
            return;
        }
        try {
            new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
        } catch (Exception e) {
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

    static String money(double amount) {
        return String.format(Locale.US, "%.2f EGP", amount);
    }

    static void printTitle(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
        System.out.println();
    }

    static void printMenu(List<String> options, String zeroLabel) {
        for (int i = 0; i < options.size(); i++) {
            System.out.printf("%3d. %s%n", i + 1, options.get(i));
        }
        System.out.println("  0. " + zeroLabel);
    }

    static void welcome(User user, List<String> options) {
        Screen.clear();
        printTitle("Welcome, " + user.getName() + " (" + user.getRole().getLabel() + ")");
        printMenu(options, "Log out");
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

    static void logout() {
        Auth.logout();
        System.out.println("Logged out.");
        Screen.pause();
    }
}
