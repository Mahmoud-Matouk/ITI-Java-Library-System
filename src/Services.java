
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

final class UserService {

    private UserService() {
    }

    static int createFirstAdmin(String name, String phone, String username, String password) {
        if (UserDao.count() > 0) {
            throw new CustomException("Initial setup has already been completed.");
        }
        return createAccount(name, phone, username, password, Role.ADMIN);
    }

    static int register(String name, String phone, String username, String password) {
        return createAccount(name, phone, username, password, Role.CUSTOMER);
    }

    static int addStaff(Role role, String name, String phone, String username, String password) {
        Auth.requireRole(Role.ADMIN);
        if (role != Role.LIBRARIAN && role != Role.ADMIN) {
            throw new CustomException("Only librarian or admin accounts can be added.");
        }
        return createAccount(name, phone, username, password, role);
    }

    private static int createAccount(String name, String phone, String username, String password, Role role) {
        String cleanName = Validation.name(name);
        String cleanPhone = Validation.phone(phone);
        String cleanUsername = Validation.username(username);
        String cleanPassword = Validation.password(password);
        if (UserDao.usernameExists(cleanUsername)) {
            throw new CustomException("Username '" + cleanUsername + "' is already taken.");
        }
        if (UserDao.phoneExists(cleanPhone)) {
            throw new CustomException("Phone number '" + cleanPhone + "' is already registered.");
        }
        return UserDao.insert(cleanName, cleanPhone, cleanUsername, Auth.hashPassword(cleanPassword), role, true);
    }

    static void changeOwnPassword(String oldPassword, String newPassword) {
        User caller = Auth.getCurrentUser();
        User fresh = UserDao.findById(caller.getId())
                .orElseThrow(() -> new CustomException("Your account no longer exists."));
        if (oldPassword == null || !Auth.verifyPassword(oldPassword, fresh.getPassword())) {
            throw new CustomException("The current password is incorrect.");
        }
        UserDao.updatePassword(caller.getId(), Auth.hashPassword(Validation.password(newPassword)));
    }

    static List<User> listUsers() {
        Auth.requireRole(Role.ADMIN);
        return UserDao.findAll();
    }

    static List<User> searchByName(String part) {
        Auth.requireRole(Role.ADMIN);
        String needle = Validation.searchName(part).toLowerCase(Locale.ROOT);
        return UserDao.findAll().stream()
                .filter(user -> user.getName().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(User::getId))
                .collect(Collectors.toList());
    }

    static void setActive(int userId, boolean active) {
        User caller = Auth.requireRole(Role.ADMIN);
        User target = UserDao.findById(userId)
                .orElseThrow(() -> new CustomException("User " + userId + " was not found."));
        if (active) {
            if (target.isActive()) {
                throw new CustomException("User '" + target.getUsername() + "' is already active.");
            }
            UserDao.updateActive(userId, true);
            return;
        }
        if (target.getId() == caller.getId()) {
            throw new CustomException("You cannot deactivate your own account.");
        }
        if (!target.isActive()) {
            throw new CustomException("User '" + target.getUsername() + "' is already inactive.");
        }
        boolean hasActiveLoans = LoanDao.findAll().stream()
                .anyMatch(loan -> loan.getUserId() == target.getId() && loan.getReturnDate() == null);
        if (target.getRole() == Role.CUSTOMER && hasActiveLoans) {
            throw new CustomException("Cannot deactivate customer '" + target.getName() + "' because they still have items.");
        }
        UserDao.updateActive(userId, false);
    }

    static void resetPassword(int userId, String newPassword) {
        Auth.requireRole(Role.ADMIN);
        String cleanNew = Validation.password(newPassword);
        UserDao.findById(userId)
                .orElseThrow(() -> new CustomException("User " + userId + " was not found."));
        UserDao.updatePassword(userId, Auth.hashPassword(cleanNew));
    }
}

final class ItemService {

    private static final double MAX_FINE = 99999999.99;

    private ItemService() {
    }

    static List<ItemView> showAll() {
        Auth.getCurrentUser();
        return itemViews();
    }

    static List<ItemView> searchByTitle(String query) {
        Auth.getCurrentUser();
        String needle = Validation.searchTitle(query).toLowerCase(Locale.ROOT);
        return itemViews().stream()
                .filter(view -> view.getItem().getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    static Optional<ItemView> findViewById(int itemId) {
        return itemViews().stream().filter(view -> view.getItem().getId() == itemId).findFirst();
    }

    private static List<ItemView> itemViews() {
        List<Loan> activeLoans = LoanDao.findAll().stream()
                .filter(loan -> loan.getReturnDate() == null)
                .collect(Collectors.toList());
        return ItemDao.findAll().stream()
                .map(item -> new ItemView(item, item.getTotalCopies() - (int) activeLoans.stream()
                        .filter(loan -> loan.getItemId() == item.getId()).count()))
                .collect(Collectors.toList());
    }

    static int addItem(String title, ItemType type, int copies) {
        Auth.requireRole(Role.LIBRARIAN);
        String cleanTitle = Validation.title(title);
        if (type == null) {
            throw new CustomException("Item type is required.");
        }
        if (copies < 1) {
            throw new CustomException("Number of copies must be at least 1.");
        }
        if (!ItemDao.findRule(type).isPresent()) {
            throw new CustomException("Item type '" + type.getLabel() + "' is not configured in the database.");
        }
        return ItemDao.insertItem(cleanTitle, type, copies);
    }

    static void removeItem(int itemId) {
        Auth.requireRole(Role.LIBRARIAN);
        Item item = ItemDao.findById(itemId)
                .orElseThrow(() -> new CustomException("Sorry: there is no item " + itemId + "."));
        boolean borrowed = LoanDao.findAll().stream().anyMatch(loan -> loan.getItemId() == itemId);
        if (borrowed) {
            throw new CustomException("Item \"" + item.getTitle() + "\" cannot be removed because it has been borrowed before.");
        }
        ItemDao.deleteItem(itemId);
    }

    static List<ItemTypeRule> getRules() {
        Auth.requireRole(Role.ADMIN);
        return ItemDao.findAllRules();
    }

    static void changeRules(ItemType type, int loanPeriodDays, double dailyFine) {
        Auth.requireRole(Role.ADMIN);
        if (type == null) {
            throw new CustomException("Item type is required.");
        }
        if (loanPeriodDays < 1) {
            throw new CustomException("Loan period must be at least 1 day.");
        }
        if (!Double.isFinite(dailyFine) || dailyFine < 0) {
            throw new CustomException("Daily fine cannot be negative.");
        }
        double cleanFine = Math.round(dailyFine * 100.0) / 100.0;
        if (cleanFine > MAX_FINE) {
            throw new CustomException("Daily fine is too large (maximum " + String.format(Locale.US, "%.2f", MAX_FINE) + ").");
        }
        ItemDao.updateRule(type, loanPeriodDays, cleanFine);
    }
}

final class LoanService {

    static final int MAX_ACTIVE_LOANS = 3;

    private LoanService() {
    }

    static LoanView borrow(int itemId) {
        User caller = Auth.requireRole(Role.CUSTOMER);
        int customerId = caller.getId();
        LocalDate today = LocalDate.now();

        ItemView itemView = ItemService.findViewById(itemId)
                .orElseThrow(() -> new CustomException("Sorry: there is no item " + itemId + "."));
        Item item = itemView.getItem();

        List<Loan> activeLoans = LoanDao.findAll().stream()
                .filter(loan -> loan.getReturnDate() == null)
                .collect(Collectors.toList());

        if (itemView.getAvailableCopies() <= 0) {
            throw new CustomException("Sorry: no copies of \"" + item.getTitle() + "\" are available right now.");
        }
        if (activeLoans.stream().filter(loan -> loan.getUserId() == customerId).count() >= MAX_ACTIVE_LOANS) {
            throw new CustomException("You already have " + MAX_ACTIVE_LOANS + " items. Return one before borrowing another.");
        }
        if (activeLoans.stream().anyMatch(loan -> loan.getUserId() == customerId && loan.getItemId() == itemId)) {
            throw new CustomException("You already have a copy of \"" + item.getTitle() + "\".");
        }
        if (activeLoans.stream().anyMatch(loan -> loan.getUserId() == customerId && loan.getDueDate().isBefore(today))) {
            throw new CustomException("You have a late item. Return it before borrowing another item.");
        }

        ItemTypeRule rule = ItemDao.findRule(item.getType())
                .orElseThrow(() -> new CustomException("Loan rules for item type " + item.getType().getLabel() + " are missing."));
        LocalDate dueDate = today.plusDays(rule.getLoanPeriodDays());
        int loanId = LoanDao.insertLoan(customerId, itemId, today, dueDate);
        return new LoanView(loanId, customerId, caller.getName(), itemId, item.getTitle(), item.getType(), today, dueDate);
    }

    static List<LoanView> myItems() {
        User caller = Auth.requireRole(Role.CUSTOMER);
        return activeLoanViews(caller.getId());
    }

    static ReturnResult returnItem(String customerUsername, int itemId) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        LocalDate today = LocalDate.now();
        LoanView loan = activeLoanViews(customer.getId()).stream()
                .filter(view -> view.getItemId() == itemId)
                .findFirst()
                .orElseThrow(() -> new CustomException(
                        "Customer '" + customer.getUsername() + "' does not have item " + itemId + "."));
        return completeReturn(loan, today);
    }

    static List<ReturnResult> returnAll(String customerUsername) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        List<LoanView> activeLoans = activeLoanViews(customer.getId());
        if (activeLoans.isEmpty()) {
            throw new CustomException("Customer '" + customer.getUsername() + "' has no borrowed items to return.");
        }
        LocalDate today = LocalDate.now();
        Map<ItemType, ItemTypeRule> rules = ItemDao.findAllRules().stream()
                .collect(Collectors.toMap(ItemTypeRule::getType, rule -> rule));
        List<ReturnResult> results = new ArrayList<>();
        for (LoanView loan : activeLoans) {
            ItemTypeRule rule = rules.get(loan.getItemType());
            if (rule == null) {
                throw new CustomException("Loan rules for " + loan.getItemType().getLabel() + " are missing.");
            }
            results.add(finishReturn(loan, today, rule));
        }
        return results;
    }

    static List<LoanView> customerItems(String customerUsername) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        return activeLoanViews(customer.getId());
    }

    static List<LateItemView> lateItems() {
        Auth.requireRole(Role.LIBRARIAN);
        LocalDate today = LocalDate.now();
        List<LoanView> lateLoans = toLoanViews(LoanDao.findAll().stream()
                .filter(loan -> loan.getReturnDate() == null && loan.getDueDate().isBefore(today))
                .sorted(Comparator.comparing(Loan::getDueDate).thenComparingInt(Loan::getId))
                .collect(Collectors.toList()));
        return lateLoans.stream()
                .map(loan -> new LateItemView(loan.getCustomerName(), loan.getItemTitle(), loan.getDueDate(),
                        ChronoUnit.DAYS.between(loan.getDueDate(), today)))
                .collect(Collectors.toList());
    }

    private static List<LoanView> activeLoanViews(int userId) {
        List<Loan> active = LoanDao.findAll().stream()
                .filter(loan -> loan.getUserId() == userId && loan.getReturnDate() == null)
                .sorted(Comparator.comparing(Loan::getDueDate).thenComparingInt(Loan::getId))
                .collect(Collectors.toList());
        return toLoanViews(active);
    }

    private static List<LoanView> toLoanViews(List<Loan> loans) {
        Map<Integer, User> users = UserDao.findAll().stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        Map<Integer, Item> items = ItemDao.findAll().stream()
                .collect(Collectors.toMap(Item::getId, item -> item));
        return loans.stream()
                .map(loan -> {
                    User user = users.get(loan.getUserId());
                    Item item = items.get(loan.getItemId());
                    return new LoanView(loan.getId(), loan.getUserId(), user.getName(), loan.getItemId(),
                            item.getTitle(), item.getType(), loan.getBorrowDate(), loan.getDueDate());
                })
                .collect(Collectors.toList());
    }

    private static ReturnResult completeReturn(LoanView loan, LocalDate today) {
        ItemTypeRule rule = ItemDao.findRule(loan.getItemType())
                .orElseThrow(() -> new CustomException("Loan rules for item type " + loan.getItemType().getLabel() + " are missing."));
        return finishReturn(loan, today, rule);
    }

    private static ReturnResult finishReturn(LoanView loan, LocalDate today, ItemTypeRule rule) {
        long lateDays = Math.max(0, ChronoUnit.DAYS.between(loan.getDueDate(), today));
        double fine = calculateFine(lateDays, rule.getDailyFine());
        if (!LoanDao.markReturned(loan.getLoanId(), today, fine)) {
            throw new CustomException("That item has already been returned.");
        }
        return new ReturnResult(loan.getLoanId(), loan.getCustomerName(), loan.getItemTitle(),
                loan.getItemType(), loan.getDueDate(), today, lateDays, fine);
    }

    private static double calculateFine(long lateDays, double dailyFine) {
        if (lateDays <= 0) {
            return 0.0;
        }
        return Math.round(dailyFine * lateDays * 100.0) / 100.0;
    }

    private static User findCustomer(String username) {
        String clean = Validation.username(username);
        User user = UserDao.findByUsername(clean)
                .orElseThrow(() -> new CustomException("No user with username '" + clean + "'."));
        if (user.getRole() != Role.CUSTOMER) {
            throw new CustomException("User '" + clean + "' is not a customer.");
        }
        return user;
    }
}

final class ReportService {

    private ReportService() {
    }

    static LibraryReport generate() {
        Auth.requireRole(Role.LIBRARIAN);
        List<Item> items = ItemDao.findAll();
        List<Loan> loans = LoanDao.findAll();

        Map<ItemType, Long> itemsPerType = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            itemsPerType.put(type, items.stream().filter(item -> item.getType() == type).count());
        }

        Map<Integer, Item> itemsById = items.stream()
                .collect(Collectors.toMap(Item::getId, item -> item));
        List<LibraryReport.TopItem> topBorrowed = loans.stream()
                .collect(Collectors.groupingBy(Loan::getItemId, Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> itemsById.containsKey(entry.getKey()))
                .map(entry -> {
                    Item item = itemsById.get(entry.getKey());
                    return new LibraryReport.TopItem(item.getId(), item.getTitle(), item.getType(), entry.getValue());
                })
                .sorted(Comparator.comparingLong(LibraryReport.TopItem::getBorrowCount).reversed()
                        .thenComparing(LibraryReport.TopItem::getTitle, String.CASE_INSENSITIVE_ORDER))
                .limit(3)
                .collect(Collectors.toList());

        double totalFines = Math.round(loans.stream()
                .mapToDouble(Loan::getFine)
                .sum() * 100.0) / 100.0;

        return new LibraryReport(itemsPerType, topBorrowed, totalFines);
    }
}
