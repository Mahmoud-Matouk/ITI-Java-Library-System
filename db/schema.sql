CREATE DATABASE IF NOT EXISTS library_system
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE library_system;

CREATE TABLE IF NOT EXISTS item_types (
  type             ENUM('BOOK','MAGAZINE','DVD') PRIMARY KEY,
  loan_period_days INT           NOT NULL,
  daily_fine       DECIMAL(10,2) NOT NULL,
  CONSTRAINT chk_item_types_loan_period CHECK (loan_period_days > 0),
  CONSTRAINT chk_item_types_daily_fine  CHECK (daily_fine >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS users (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  phone         VARCHAR(20)  NOT NULL,
  username      VARCHAR(50)  NOT NULL,
  `password`    VARCHAR(255) NOT NULL,
  role          ENUM('ADMIN','LIBRARIAN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
  active        BOOLEAN NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_username UNIQUE (username),
  CONSTRAINT uq_users_phone UNIQUE (phone)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS items (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  title        VARCHAR(255) NOT NULL,
  type         ENUM('BOOK','MAGAZINE','DVD') NOT NULL,
  total_copies INT NOT NULL,
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_items_type FOREIGN KEY (type) REFERENCES item_types(type),
  CONSTRAINT chk_items_total_copies CHECK (total_copies > 0),
  INDEX idx_items_title (title)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS loans (
  id             INT AUTO_INCREMENT PRIMARY KEY,
  user_id        INT NOT NULL,
  item_id        INT NOT NULL,
  borrow_date    DATE NOT NULL,
  due_date       DATE NOT NULL,
  return_date    DATE NULL,
  fine           DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  active_item_id INT GENERATED ALWAYS AS (IF(return_date IS NULL, item_id, NULL)) STORED,
  CONSTRAINT fk_loans_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_loans_item FOREIGN KEY (item_id) REFERENCES items(id),
  CONSTRAINT chk_loans_due_after_borrow CHECK (due_date >= borrow_date),
  CONSTRAINT chk_loans_fine_non_negative CHECK (fine >= 0),
  CONSTRAINT uq_loans_one_active_copy UNIQUE (user_id, active_item_id),
  INDEX idx_loans_user (user_id, return_date),
  INDEX idx_loans_item (item_id, return_date)
) ENGINE=InnoDB;
