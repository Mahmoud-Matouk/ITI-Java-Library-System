# Library System — Architecture & Project Structure

Console-based library system in Java with MySQL (JDBC). The implementation is deliberately compact: **13 source files** in the default package, no sub-packages, static DAOs/services, one `CustomException`, enum-based roles and item types, and regex validation on every user-entered text field.

---

## 1. Stack & defaults

| Concern          | Choice                                                                      |
| ---------------- | --------------------------------------------------------------------------- |
| Language         | Java 11+ compatible (compiled with JDK 25)                                  |
| Storage          | MySQL 8 on `127.0.0.1:3306`, database `library_system`                      |
| DB access        | JDBC (`mysql-connector-j`); one persistent connection opened at startup     |
| Password hashing | BCrypt via `jbcrypt` (`Auth.hashPassword` / `Auth.verifyPassword`)          |
| Money / dates    | `double` for fines; `java.time.LocalDate`                                   |
| Configuration    | `.env` at project root, loaded by `Database.init` (OS env overrides `.env`) |
| Build            | plain `javac` + `lib/*.jar` + `build.ps1` / `run.ps1` (no Maven)            |

---

## 2. Project structure

Everything is in the default package directly under `src/` — no folders, no base package.

```
LibrarySystem/
├── .env                      # real local config — GITIGNORED
├── .env.example              # committed template with placeholders
├── .gitignore                # .env, out/, *.class, IDE files
├── project_structure.md
├── build.ps1                 # compile all sources into out/
├── run.ps1                   # java -cp "out;lib/*" Main
├── reset.ps1                 # clear the database and seed 1 admin (Matouk / password123)
├── db/
│   ├── schema.sql            # database + 4 tables (item_types, users, items, loans)
│   └── seed.sql              # 3 item_types rows + default admin (Matouk / password123)
├── lib/
│   ├── mysql-connector-j-8.4.0.jar
│   └── jbcrypt-0.4.jar
├── out/                      # compiled classes — GITIGNORED
└── src/
    ├── Main.java             # startup, first-admin bootstrap, role menu loop
    ├── Database.java         # .env reader, config, persistent JDBC connection
    ├── CustomException.java  # single unchecked application exception
    ├── Enums.java            # Role and ItemType enums with getLabel()
    ├── Models.java           # User, Item, ItemTypeRule, Loan, views, report
    ├── Auth.java             # login/logout/user/check/getCurrentUser/requireRole
    ├── Validation.java       # English-only regex validation for every text field
    ├── UserDao.java          # simple row load/save for users
    ├── ItemDao.java          # simple row load/save for items + item_types
    ├── LoanDao.java          # simple row load/save for loans
    ├── Services.java         # UserService, ItemService, LoanService, ReportService
    ├── Helpers.java          # Input, Screen (clear/pause), Formats, Prompts
    └── Menus.java            # FirstMenu and the Customer, Librarian, Admin menus
```

---

## 3. Database schema

Database `library_system`, `utf8mb4`. Four tables (`db/schema.sql`):

- `item_types(type ENUM('BOOK','MAGAZINE','DVD') PK, loan_period_days INT > 0, daily_fine DECIMAL(10,2) >= 0)`
- `users(id PK, name, phone UNIQUE, username UNIQUE, `password`, role ENUM, active BOOL, created_at)`
- `items(id PK, title, type FK -> item_types, total_copies > 0, created_at)`
- `loans(id PK, user_id FK, item_id FK, borrow_date, due_date >= borrow_date, return_date NULL, fine >= 0)`
    - `active_item_id` generated column + `UNIQUE(user_id, active_item_id)` guarantees at most one active loan of the same item per customer.
    - Available copies are **calculated**: `total_copies - COUNT(active loans of the item)`.

Seed: Book 14 days / 2.00 EGP, Magazine 7 days / 1.00 EGP, DVD 3 days / 5.00 EGP, plus one admin account: **Mahmoud Matouk / Matouk / 01146263393 / password123**.

### Reset command

```powershell
.\reset.ps1
```

Drops the database configured in `.env`, recreates it from `db/schema.sql`, and inserts the loan rules plus the single admin from `db/seed.sql` (BCrypt-hashed password). Reads `.env` (OS env overrides `.env`) and finds `mysql.exe` via PATH, `MYSQL_HOME`, or the standard MySQL install folder.

---

## 4. Design rules

- **Enums instead of subclasses:** `Role` (`ADMIN`, `LIBRARIAN`, `CUSTOMER`) and `ItemType` (`BOOK`, `MAGAZINE`, `DVD`) live in `Enums.java` and each provides `getLabel()`. `User` and `Item` are single concrete classes carrying the enum value.
- **Single exception:** every application error throws `CustomException` (unchecked); there is no exception hierarchy.
- **DB access:** `UserDao`, `ItemDao`, `LoanDao` only load/save rows. Searching, filtering, joins, availability, late items, and reports are done in Java with streams inside `Services.java`.
- **Connection:** `Database.init` reads `.env` and opens one static connection at startup. `Database.getConnection()` returns that persistent connection; operations do not open or close it and there are no transactions.
- **Authentication:** `Auth` is a static facade (Laravel-style): `Auth.login`, `Auth.logout`, `Auth.user()`, `Auth.check()`, `Auth.getCurrentUser()`, `Auth.requireRole(...)`. Three failed login attempts in a row exit the program. Deactivated accounts cannot log in.
- **Authorization:** every service method calls `Auth.getCurrentUser()` or `Auth.requireRole(...)` explicitly.
- **First-admin bootstrap:** when `users` is empty, `Main` calls `FirstMenu.createFirstAdmin()` before the login menu; it goes through the same validation and BCrypt hashing as every other account.
- **Password change:** `UserService.changeOwnPassword(oldPw, newPw)` verifies the current password, then hashes the new one. Admins can reset any user's password.
- **Borrowing rules** (checked in this order): item exists -> copies available -> fewer than 3 active loans -> no active copy of the same item -> no overdue item. Dates are set by the program (borrow = today, due = today + current loan period).
- **Returning:** librarian enters customer username and item id, or returns all items of a customer with a simple loop. Fine = `lateDays * current dailyFine` on return day; existing loans keep their due dates when rules change.
- **Removal:** an item can be removed only if it has never been borrowed. Customers with active loans cannot be deactivated.
- **Streams:** case-insensitive title/name search, availability joins, late-items mapping, and the report (items per type, top 3 most borrowed, total fines) use the Stream API.
- **Report** counts item records per type (all three types shown), top 3 items by number of loans (all loans, active + returned), and sum of fines on loans.
- **Clear screen:** `Screen.clear()` clears the terminal before each menu (Windows `cmd /c cls`) and `Screen.pause()` shows "Press Enter to continue..." after each action so results stay readable. Both are disabled automatically when input/output is redirected (piped input, logs).
- **Menus:** each menu keeps its labels in a `List<String>`; `Formats.printMenu` loops over the list and always adds `0` as logout (or exit on the first menu).

---

## 5. Validation (English-only regex) — `Validation.java`

Every text field is matched against an ASCII-only regex; non-English characters (Arabic, etc.) and emoji are rejected with a clear message:

| Field        | Regex                                                   | Rule                                                               |
| ------------ | ------------------------------------------------------- | ------------------------------------------------------------------ |
| Name         | `^[A-Za-z][A-Za-z .'-]{0,99}$`                          | Starts with letter; English letters, space, `.`, `'`, `-`; max 100 |
| Phone        | `^\+?[0-9]{7,19}$`                                      | Optional `+`, 7–19 English digits                                  |
| Username     | `^[A-Za-z0-9_]{3,50}$`                                  | 3–50 English letters, digits, underscore                           |
| Password     | `^[!-~]{8,72}$`                                         | 8–72 printable ASCII, no spaces                                    |
| Title        | `^[A-Za-z0-9][A-Za-z0-9 .,:;'&()\-+!_/?]{0,254}$`       | Max 255, basic punctuation allowed                                 |
| Title search | `^(?=.*[A-Za-z0-9])[A-Za-z0-9 .,:;'&()\-+!_/?]{1,100}$` | Must contain a letter/digit                                        |
| Name search  | `^(?=.*[A-Za-z])[A-Za-z .'-]{1,100}$`                   | Must contain a letter                                              |

Numeric inputs use built-in parsing (`Integer.parseInt` / `Double.parseDouble`) and re-prompt on invalid input; menu choices re-prompt on bad input.

---

## 6. Menus & flows

- **First-time setup:** Name, Phone, Username, Password (only when no users exist).
- **First menu:** 1. Log in, 2. Register (customer), 0. Exit.
- **Customer:** 1. Show all items, 2. Search by title, 3. Borrow an item, 4. My items, 5. Change password, 0. Log out.
- **Librarian:** 1. Show all items, 2. Search by title, 3. Add an item, 4. Remove an item, 5. Return an item, 6. Return all items of a customer, 7. Show a customer's items, 8. Late items, 9. Report, 10. Change password, 0. Log out.
- **Admin:** 1. Show all users, 2. Search user by name, 3. Add a librarian, 4. Add an admin, 5. Deactivate a user, 6. Activate a user, 7. Reset a user's password, 8. Show all items, 9. Search by title, 10. Change loan period and fine, 11. Change password, 0. Log out.

`Main` loops: while logged out show the first menu; after login dispatch on `Auth.getCurrentUser().getRole()` to the matching menu; after logout return to the first menu. EOF on input exits cleanly. Every menu iteration starts with a clear screen and pauses after the action in interactive terminals.

---

## 7. Conventions

- Java 11-compatible syntax (no records, no switch expressions); `Collectors.toList()`.
- Unchecked `CustomException` only. Menus catch `CustomException` per action and keep running; startup errors print to stderr and exit 1.
- Fees stored as `double`, rounded to 2 decimals and formatted as `x.xx EGP`; tables align with `System.out.printf`.
- Unknown menu choice: "Please choose a number from the menu."; non-numeric: "Please type a number from the menu."
