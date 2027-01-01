import java.time.LocalDate;
import java.util.List;
import java.util.Map;

class User {
    private final int id;
    private final String name;
    private final String phone;
    private final String username;
    private final String password;
    private final Role role;
    private final boolean active;

    User(int id, String name, String phone, String username, String password, Role role, boolean active) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.username = username;
        this.password = password;
        this.role = role;
        this.active = active;
    }

    int getId() { return id; }
    String getName() { return name; }
    String getPhone() { return phone; }
    String getUsername() { return username; }
    String getPassword() { return password; }
    Role getRole() { return role; }
    boolean isActive() { return active; }
}

class Item {
    private final int id;
    private final String title;
    private final ItemType type;
    private final int totalCopies;

    Item(int id, String title, ItemType type, int totalCopies) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.totalCopies = totalCopies;
    }

    int getId() { return id; }
    String getTitle() { return title; }
    ItemType getType() { return type; }
    int getTotalCopies() { return totalCopies; }
}

class ItemTypeRule {
    private final ItemType type;
    private final int loanPeriodDays;
    private final double dailyFine;

    ItemTypeRule(ItemType type, int loanPeriodDays, double dailyFine) {
        this.type = type;
        this.loanPeriodDays = loanPeriodDays;
        this.dailyFine = dailyFine;
    }

    ItemType getType() { return type; }
    int getLoanPeriodDays() { return loanPeriodDays; }
    double getDailyFine() { return dailyFine; }
}

class Loan {
    private final int id;
    private final int userId;
    private final int itemId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private final LocalDate returnDate;
    private final double fine;

    Loan(int id, int userId, int itemId, LocalDate borrowDate, LocalDate dueDate,
         LocalDate returnDate, double fine) {
        this.id = id;
        this.userId = userId;
        this.itemId = itemId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.fine = fine;
    }

    int getId() { return id; }
    int getUserId() { return userId; }
    int getItemId() { return itemId; }
    LocalDate getBorrowDate() { return borrowDate; }
    LocalDate getDueDate() { return dueDate; }
    LocalDate getReturnDate() { return returnDate; }
    double getFine() { return fine; }
}

class ItemView {
    private final Item item;
    private final int availableCopies;

    ItemView(Item item, int availableCopies) {
        this.item = item;
        this.availableCopies = availableCopies;
    }

    Item getItem() { return item; }
    int getAvailableCopies() { return availableCopies; }
    int getTotalCopies() { return item.getTotalCopies(); }
}

class LoanView {
    private final int loanId;
    private final int customerId;
    private final String customerName;
    private final int itemId;
    private final String itemTitle;
    private final ItemType itemType;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;

    LoanView(int loanId, int customerId, String customerName, int itemId, String itemTitle,
             ItemType itemType, LocalDate borrowDate, LocalDate dueDate) {
        this.loanId = loanId;
        this.customerId = customerId;
        this.customerName = customerName;
        this.itemId = itemId;
        this.itemTitle = itemTitle;
        this.itemType = itemType;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
    }

    int getLoanId() { return loanId; }
    int getCustomerId() { return customerId; }
    String getCustomerName() { return customerName; }
    int getItemId() { return itemId; }
    String getItemTitle() { return itemTitle; }
    ItemType getItemType() { return itemType; }
    LocalDate getBorrowDate() { return borrowDate; }
    LocalDate getDueDate() { return dueDate; }
}

class LateItemView {
    private final String customerName;
    private final String itemTitle;
    private final LocalDate dueDate;
    private final long daysLate;

    LateItemView(String customerName, String itemTitle, LocalDate dueDate, long daysLate) {
        this.customerName = customerName;
        this.itemTitle = itemTitle;
        this.dueDate = dueDate;
        this.daysLate = daysLate;
    }

    String getCustomerName() { return customerName; }
    String getItemTitle() { return itemTitle; }
    LocalDate getDueDate() { return dueDate; }
    long getDaysLate() { return daysLate; }
}

class ReturnResult {
    private final int loanId;
    private final String customerName;
    private final String itemTitle;
    private final ItemType itemType;
    private final LocalDate dueDate;
    private final LocalDate returnDate;
    private final long lateDays;
    private final double fine;

    ReturnResult(int loanId, String customerName, String itemTitle, ItemType itemType,
                    LocalDate dueDate, LocalDate returnDate, long lateDays, double fine) {
        this.loanId = loanId;
        this.customerName = customerName;
        this.itemTitle = itemTitle;
        this.itemType = itemType;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.lateDays = lateDays;
        this.fine = fine;
    }

    int getLoanId() { return loanId; }
    String getCustomerName() { return customerName; }
    String getItemTitle() { return itemTitle; }
    ItemType getItemType() { return itemType; }
    LocalDate getDueDate() { return dueDate; }
    LocalDate getReturnDate() { return returnDate; }
    long getLateDays() { return lateDays; }
    double getFine() { return fine; }
}

class LibraryReport {
    private final Map<ItemType, Long> itemsPerType;
    private final List<TopItem> topBorrowed;
    private final double totalFines;

    LibraryReport(Map<ItemType, Long> itemsPerType, List<TopItem> topBorrowed, double totalFines) {
        this.itemsPerType = itemsPerType;
        this.topBorrowed = topBorrowed;
        this.totalFines = totalFines;
    }

    Map<ItemType, Long> getItemsPerType() { return itemsPerType; }
    List<TopItem> getTopBorrowed() { return topBorrowed; }
    double getTotalFines() { return totalFines; }

    static class TopItem {
        private final int itemId;
        private final String title;
        private final ItemType type;
        private final long borrowCount;

        TopItem(int itemId, String title, ItemType type, long borrowCount) {
            this.itemId = itemId;
            this.title = title;
            this.type = type;
            this.borrowCount = borrowCount;
        }

        int getItemId() { return itemId; }
        String getTitle() { return title; }
        ItemType getType() { return type; }
        long getBorrowCount() { return borrowCount; }
    }
}
