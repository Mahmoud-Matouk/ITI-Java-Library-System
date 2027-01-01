
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

final class UserService {

    private UserService() {
    }

    static int createFirstAdmin(String name, String phone, String username, String password) {
        if (UserDao.count() > 0) {
            throw new AuthorizationException("Initial setup has already been completed.");
        }
        return createAccount(name, phone, username, password, Role.ADMIN);
    }

    static int register(String name, String phone, String username, String password) {
        return createAccount(name, phone, username, password, Role.CUSTOMER);
    }

    static int addStaff(Role role, String name, String phone, String username, String password) {
        Auth.requireRole(Role.ADMIN);
        if (role != Role.LIBRARIAN && role != Role.ADMIN) {
            throw new ValidationException("Only librarian or admin accounts can be added.");
        }
        return createAccount(name, phone, username, password, role);
    }

    private static int createAccount(String name, String phone, String username, String password, Role role) {
        String cleanName = Validation.name(name);
        String cleanPhone = Validation.phone(phone);
        String cleanUsername = Validation.username(username);
        String cleanPassword = Validation.password(password);

        if (UserDao.usernameExists(cleanUsername)) {
            throw new ValidationException("Username '" + cleanUsername + "' is already taken.");
        }
        if (UserDao.phoneExists(cleanPhone)) {
            throw new ValidationException("Phone number '" + cleanPhone + "' is already registered.");
        }
        return UserDao.insert(cleanName, cleanPhone, cleanUsername, Auth.hashPassword(cleanPassword), role, true);
    }

    static void changeOwnPassword(String oldPassword, String newPassword) {
        User caller = Auth.getCurrentUser();
        User fresh = UserDao.findById(caller.getId())
                .orElseThrow(() -> new NotFoundException("Your account no longer exists."));
        if (oldPassword == null || !Auth.verifyPassword(oldPassword, fresh.getPasswordHash())) {
            throw new ValidationException("The current password is incorrect.");
        }
        String cleanNew = Validation.password(newPassword);
        UserDao.updatePassword(caller.getId(), Auth.hashPassword(cleanNew));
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
                        .thenComparing(User::getId))
                .collect(Collectors.toList());
    }

    static void setActive(int userId, boolean active) {
        User caller = Auth.requireRole(Role.ADMIN);
        User target = UserDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found."));

        if (active) {
            if (target.isActive()) {
                throw new BusinessRuleException("User '" + target.getUsername() + "' is already active.");
            }
            UserDao.updateActive(userId, true);
            return;
        }

        if (target.getId() == caller.getId()) {
            throw new BusinessRuleException("You cannot deactivate your own account.");
        }
        if (!target.isActive()) {
            throw new BusinessRuleException("User '" + target.getUsername() + "' is already inactive.");
        }
        if (target.getRole() == Role.CUSTOMER && LoanDao.countActiveByUser(target.getId()) > 0) {
            throw new BusinessRuleException(
                    "Cannot deactivate customer '" + target.getName() + "' because they still have items.");
        }
        UserDao.updateActive(userId, false);
    }

    static void resetPassword(int userId, String newPassword) {
        Auth.requireRole(Role.ADMIN);
        String cleanNew = Validation.password(newPassword);
        UserDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found."));
        UserDao.updatePassword(userId, Auth.hashPassword(cleanNew));
    }
}

final class ItemService {

    private static final BigDecimal MAX_FINE = new BigDecimal("99999999.99");

    private ItemService() {
    }

    static List<ItemView> showAll() {
        Auth.getCurrentUser();
        return ItemDao.findAllWithAvailability();
    }

    static List<ItemView> searchByTitle(String query) {
        Auth.getCurrentUser();
        String needle = Validation.searchTitle(query).toLowerCase(Locale.ROOT);
        return ItemDao.findAllWithAvailability().stream()
                .filter(view -> view.getItem().getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    static int addItem(String title, ItemType type, int copies) {
        Auth.requireRole(Role.LIBRARIAN);
        String cleanTitle = Validation.title(title);
        if (type == null) {
            throw new ValidationException("Item type is required.");
        }
        if (copies < 1) {
            throw new ValidationException("Number of copies must be at least 1.");
        }
        if (!ItemDao.findRule(type).isPresent()) {
            throw new NotFoundException("Item type '" + type.getLabel() + "' is not configured in the database.");
        }
        return ItemDao.insertItem(cleanTitle, type, copies);
    }

    static void removeItem(int itemId) {
        Auth.requireRole(Role.LIBRARIAN);
        ItemView view = ItemDao.findByIdWithAvailability(itemId)
                .orElseThrow(() -> new NotFoundException("Sorry: there is no item " + itemId + "."));
        if (LoanDao.existsByItem(itemId)) {
            throw new BusinessRuleException("Item \"" + view.getItem().getTitle()
                    + "\" cannot be removed because it has been borrowed before.");
        }
        ItemDao.deleteItem(itemId);
    }

    static List<ItemTypeRule> getRules() {
        Auth.requireRole(Role.ADMIN);
        return ItemDao.findRules();
    }

    static void changeRules(ItemType type, int loanPeriodDays, BigDecimal dailyFine) {
        Auth.requireRole(Role.ADMIN);
        if (type == null) {
            throw new ValidationException("Item type is required.");
        }
        if (loanPeriodDays < 1) {
            throw new ValidationException("Loan period must be at least 1 day.");
        }
        if (dailyFine == null || dailyFine.signum() < 0) {
            throw new ValidationException("Daily fine cannot be negative.");
        }
        BigDecimal cleanFine = dailyFine.setScale(2, RoundingMode.HALF_UP);
        if (cleanFine.compareTo(MAX_FINE) > 0) {
            throw new ValidationException("Daily fine is too large (maximum " + MAX_FINE.toPlainString() + ").");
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

        ItemView itemView = ItemDao.findByIdWithAvailability(itemId)
                .orElseThrow(() -> new NotFoundException("Sorry: there is no item " + itemId + "."));
        Item item = itemView.getItem();

        if (itemView.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("Sorry: no copies of \"" + item.getTitle() + "\" are available right now.");
        }
        if (LoanDao.countActiveByUser(customerId) >= MAX_ACTIVE_LOANS) {
            throw new BusinessRuleException(
                    "You already have " + MAX_ACTIVE_LOANS + " items. Return one before borrowing another.");
        }
        if (LoanDao.findActiveByUserAndItem(customerId, itemId).isPresent()) {
            throw new BusinessRuleException("You already have a copy of \"" + item.getTitle() + "\".");
        }
        if (LoanDao.hasOverdueByUser(customerId, today)) {
            throw new BusinessRuleException("You have a late item. Return it before borrowing another item.");
        }

        ItemTypeRule rule = requireRule(item.getType());
        LocalDate dueDate = today.plusDays(rule.getLoanPeriodDays());
        int loanId = LoanDao.insertLoan(customerId, itemId, today, dueDate);
        return new LoanView(loanId, customerId, caller.getName(), itemId, item.getTitle(), item.getType(), today, dueDate);
    }

    static List<LoanView> myItems() {
        User caller = Auth.requireRole(Role.CUSTOMER);
        return LoanDao.findActiveByUser(caller.getId());
    }

    static ReturnResult returnItem(String customerUsername, int itemId) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        LocalDate today = LocalDate.now();
        LoanView loan = LoanDao.findActiveByUserAndItem(customer.getId(), itemId)
                .orElseThrow(() -> new NotFoundException(
                        "Customer '" + customer.getUsername() + "' does not have item " + itemId + "."));
        return completeReturn(loan, today);
    }

    static List<ReturnResult> returnAll(String customerUsername) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        List<LoanView> activeLoans = LoanDao.findActiveByUser(customer.getId());
        if (activeLoans.isEmpty()) {
            throw new BusinessRuleException("Customer '" + customer.getUsername() + "' has no borrowed items to return.");
        }

        LocalDate today = LocalDate.now();
        Map<ItemType, ItemTypeRule> rules = new EnumMap<>(ItemType.class);
        for (ItemTypeRule rule : ItemDao.findRules()) {
            rules.put(rule.getType(), rule);
        }

        return Database.inTransaction(conn -> {
            List<ReturnResult> results = new ArrayList<>();
            for (LoanView loan : activeLoans) {
                ItemTypeRule rule = rules.get(loan.getItemType());
                if (rule == null) {
                    throw new NotFoundException("Loan rules for " + loan.getItemType().getLabel() + " are missing.");
                }
                long lateDays = Math.max(0, ChronoUnit.DAYS.between(loan.getDueDate(), today));
                BigDecimal fine = calculateFine(lateDays, rule.getDailyFine());
                if (!LoanDao.markReturned(conn, loan.getLoanId(), today, fine)) {
                    throw new BusinessRuleException("Item \"" + loan.getItemTitle() + "\" has already been returned.");
                }
                results.add(new ReturnResult(loan.getLoanId(), loan.getCustomerName(), loan.getItemTitle(),
                        loan.getItemType(), loan.getDueDate(), today, lateDays, fine));
            }
            return results;
        });
    }

    static List<LoanView> customerItems(String customerUsername) {
        Auth.requireRole(Role.LIBRARIAN);
        User customer = findCustomer(customerUsername);
        return LoanDao.findActiveByUser(customer.getId());
    }

    static List<LateItemView> lateItems() {
        Auth.requireRole(Role.LIBRARIAN);
        LocalDate today = LocalDate.now();
        return LoanDao.findOverdue(today).stream()
                .map(loan -> new LateItemView(
                        loan.getCustomerName(),
                        loan.getItemTitle(),
                        loan.getDueDate(),
                        ChronoUnit.DAYS.between(loan.getDueDate(), today)))
                .collect(Collectors.toList());
    }

    private static ReturnResult completeReturn(LoanView loan, LocalDate today) {
        ItemTypeRule rule = requireRule(loan.getItemType());
        long lateDays = Math.max(0, ChronoUnit.DAYS.between(loan.getDueDate(), today));
        BigDecimal fine = calculateFine(lateDays, rule.getDailyFine());
        if (!LoanDao.markReturned(loan.getLoanId(), today, fine)) {
            throw new BusinessRuleException("That item has already been returned.");
        }
        return new ReturnResult(loan.getLoanId(), loan.getCustomerName(), loan.getItemTitle(),
                loan.getItemType(), loan.getDueDate(), today, lateDays, fine);
    }

    private static BigDecimal calculateFine(long lateDays, BigDecimal dailyFine) {
        if (lateDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return dailyFine.multiply(BigDecimal.valueOf(lateDays)).setScale(2, RoundingMode.HALF_UP);
    }

    private static ItemTypeRule requireRule(ItemType type) {
        return ItemDao.findRule(type)
                .orElseThrow(() -> new NotFoundException(
                        "Loan rules for item type " + type.getLabel() + " are missing."));
    }

    private static User findCustomer(String username) {
        String clean = Validation.username(username);
        User user = UserDao.findByUsername(clean)
                .orElseThrow(() -> new NotFoundException("No user with username '" + clean + "'."));
        if (user.getRole() != Role.CUSTOMER) {
            throw new ValidationException("User '" + clean + "' is not a customer.");
        }
        return user;
    }
}

final class ReportService {

    private ReportService() {
    }

    static LibraryReport generate() {
        Auth.requireRole(Role.LIBRARIAN);

        List<ItemView> items = ItemDao.findAllWithAvailability();
        List<Loan> loans = LoanDao.findAll();

        Map<ItemType, Long> grouped = items.stream()
                .collect(Collectors.groupingBy(view -> view.getItem().getType(), Collectors.counting()));
        Map<ItemType, Long> itemsPerType = new EnumMap<>(ItemType.class);
        for (ItemType type : ItemType.values()) {
            itemsPerType.put(type, grouped.getOrDefault(type, 0L));
        }

        Map<Integer, Item> itemsById = items.stream()
                .collect(Collectors.toMap(view -> view.getItem().getId(), ItemView::getItem));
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

        BigDecimal totalFines = loans.stream()
                .map(Loan::getFine)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new LibraryReport(itemsPerType, topBorrowed, totalFines);
    }
}
