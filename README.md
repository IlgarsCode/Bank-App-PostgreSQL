# Bank App — Java & PostgreSQL

A **console-based** banking application written in Java 17. It manages savings and checking accounts and stores them in PostgreSQL using plain JDBC, without a framework.

> **Scope:** this is a terminal (command-line) application. It has no web interface and no REST API. The menus and messages are in Azerbaijani, and amounts are in AZN.

---

## Overview

The application shows a numbered menu in the terminal. A user can open an account, deposit and withdraw money, check a balance and apply interest. Every change is saved to PostgreSQL before it is reported as successful, so balances are kept between runs.

The project focuses on:

- object-oriented domain modelling,
- a layered structure (UI → service → repository → database),
- correct money handling with `BigDecimal`,
- input validation and error handling,
- automated tests.

## Features

| Menu | Operation | Business rules |
|:---:|---|---|
| `1` | Open an account (`saving` or `checking`) | Account number: 3–20 letters or digits, must be unique. Opening balance must be ≥ 0 |
| `2` | Deposit | Amount must be > 0, with at most 2 decimal places |
| `3` | Withdraw | Amount must be > 0 and not greater than the balance |
| `4` | Check balance | Shows the account number, type and balance |
| `5` | Apply interest | Savings: **5%**, checking: **2%**. At most **once per calendar month** per account |
| `0` | Exit | – |

### Example session

```text
--- Bank Menyusu ---
1. Hesab açmaq
2. Pul yatırmaq
3. Pul çəkmək
4. Balansı yoxlamaq
5. Faiz əlavə etmək
0. Çıxış
Seçiminizi edin: 1
Hesab nömrəsi: AZ001
Başlanğıc balans: 1000
Hesab tipi (saving/checking): saving
Hesab yaradıldı: AZ001 (saving), balans: 1000.00 AZN
...                      (the menu is shown again)
Seçiminizi edin: 3
Hesab nömrəsi: AZ001
Cari balans: 1000.00 AZN
Çıxarmaq istədiyiniz məbləğ: -500
Məbləğ müsbət olmalıdır.
```

## Technical Highlights

- **Exact money arithmetic:** `BigDecimal` in Java and `NUMERIC(15,2)` in PostgreSQL. No floating-point rounding errors.
- **Validation:** invalid amounts, account numbers and account types are rejected with clear messages. Non-numeric input is asked again and does not crash the program. Both `10.50` and `10,50` are accepted.
- **Exception hierarchy:** business errors (`AccountNotFoundException`, `InsufficientFundsException`, `InterestAlreadyAppliedException`, …) are kept separate from technical database errors (`DataAccessException`).
- **Optimistic locking:** a `version` column stops lost updates when the same account is changed by two processes at the same time.
- **SQL injection protection:** every query uses `PreparedStatement` parameters. A duplicate account number is detected from PostgreSQL's unique-violation code (`23505`).
- **No credentials in source code:** connection settings are read from environment variables.
- **Testable design:** the service depends on the `AccountRepository` interface and on an injected `Clock`. This allows tests with an in-memory repository and a fixed date.

## Technologies

| Technology | Usage |
|---|---|
| Java 17 | Application code (records, switch expressions, `Optional`, `java.time`, `BigDecimal`) |
| PostgreSQL | Data storage |
| JDBC + PostgreSQL JDBC Driver 42.7.1 | Database access |
| Maven | Build, dependency management, running the app (`exec-maven-plugin`) |
| JUnit 5 | Unit, console and integration tests |

## Architecture

```mermaid
flowchart TD
    U[User - terminal] --> UI[BankApp<br/>console UI]
    UI --> S[BankService<br/>use cases]
    S --> M[Account model<br/>SavingAccount / CheckingAccount]
    S --> R[AccountRepository<br/>interface]
    R --> J[JdbcAccountRepository<br/>JDBC]
    J --> C[DatabaseConfig<br/>environment variables]
    J --> D[(PostgreSQL<br/>accounts)]
```

| Layer | Classes | Responsibility |
|---|---|---|
| UI | `BankApp` | Menu, reading and parsing input, printing results and errors |
| Service | `BankService` | Load the account → apply the business rule → save → return the result |
| Model | `Account`, `SavingAccount`, `CheckingAccount`, `AccountType` | Balance and interest rules (no console or database code) |
| Repository | `AccountRepository`, `JdbcAccountRepository` | SQL queries, row mapping, translating SQL errors |
| Config | `DatabaseConfig` | Database connection settings |
| Exceptions | `BankException` and its subclasses, `DataAccessException` | Business and technical errors |

### Request flow — deposit

1. `BankApp` reads the account number and calls `BankService.getAccount()`.
2. `JdbcAccountRepository.findByAccountNumber()` runs a `SELECT` and creates a `SavingAccount` or `CheckingAccount`.
3. The user enters an amount. `BankService.deposit()` calls `Account.deposit()`, which validates it.
4. `JdbcAccountRepository.update()` runs `UPDATE … WHERE account_number = ? AND version = ?`.
5. Only after a successful save does `BankApp` print the new balance.

## Project Structure

```text
├── db/
│   └── schema.sql                      # Table definition
├── src/main/java/aze/edu/itbrains/
│   ├── BankApp.java                    # Entry point and console UI
│   ├── config/                         # DatabaseConfig
│   ├── exception/                      # Business and technical exceptions
│   ├── model/                          # Account, SavingAccount, CheckingAccount, AccountType
│   ├── repository/                     # AccountRepository, JdbcAccountRepository
│   └── service/                        # BankService
├── src/test/java/aze/edu/itbrains/     # JUnit 5 tests
└── pom.xml
```

## Database Design

One table, defined in [`db/schema.sql`](db/schema.sql):

| Column | Type | Constraints / purpose |
|---|---|---|
| `account_number` | `VARCHAR(20)` | Primary key |
| `balance` | `NUMERIC(15,2)` | `NOT NULL`, `CHECK (balance >= 0)` |
| `account_type` | `VARCHAR(10)` | `NOT NULL`, `'saving'` or `'checking'` |
| `last_interest_date` | `DATE` | Date interest was last applied (nullable) |
| `version` | `BIGINT` | Optimistic locking counter, default `0` |

## Getting Started

### Prerequisites

- JDK 17 or newer
- Maven 3.9+
- PostgreSQL

### 1. Create the database

```bash
createdb BankApp
psql -d BankApp -f db/schema.sql
```

### 2. Configure the connection

| Environment variable | Required | Default |
|---|:---:|---|
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/BankApp` |
| `DB_USER` | no | `postgres` |
| `DB_PASSWORD` | **yes** | – |

```bash
# Linux / macOS
export DB_PASSWORD=your_password

# Windows PowerShell
$env:DB_PASSWORD="your_password"
```

In IntelliJ IDEA, add the variables under **Run → Edit Configurations → Environment variables**.

### 3. Run

```bash
mvn compile exec:java
```

Or run `aze.edu.itbrains.BankApp` from your IDE.

## Testing

```bash
mvn test
```

The suite has **54 test cases**:

- **49** need no database: domain rules, service logic with an in-memory repository, the console flow, and configuration.
- **5** are PostgreSQL integration tests for `JdbcAccountRepository`. They are skipped unless `TEST_DB_URL` is set:

```bash
createdb BankAppTest
TEST_DB_URL=jdbc:postgresql://localhost:5432/BankAppTest \
TEST_DB_USER=postgres TEST_DB_PASSWORD=your_password \
mvn test
```

The integration tests create the table if needed and delete only the rows they insert. Always use a separate test database.

## Limitations

- Console application only. There is no web UI and no REST API.
- No user authentication. Anyone with access to the terminal can operate any account.
- No transaction history and no transfers between accounts.

## Future Improvements

- Transaction history table and transfers between accounts
- Database migrations with Flyway
- REST API with Spring Boot and Spring Data JPA
- Docker Compose for the application and PostgreSQL
- Testcontainers for integration tests
