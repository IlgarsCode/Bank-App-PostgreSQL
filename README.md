# Bank App (Java + PostgreSQL)

A console-based banking application written in Java. It manages **savings** and **checking** accounts and stores them in **PostgreSQL** using plain **JDBC**. The project uses a layered structure: console UI, service, repository and domain model.

> The user interface (menus and messages) is in Azerbaijani. Amounts are in AZN.

## Overview

The application runs in the terminal and shows a numbered menu. A user can open an account, deposit and withdraw money, check a balance and apply interest. Every change is saved to the `accounts` table before it is reported as successful, so the database is always the source of truth.

This is a learning project. It focuses on core Java, object-oriented design, JDBC and testing. It does not use a framework.

## Key Features

| Menu | Feature | Rules |
|---|---|---|
| `1` | Open a savings or checking account | Account number: 3–20 letters/digits, must be unique. Opening balance ≥ 0 |
| `2` | Deposit money | Amount > 0, at most 2 decimal places |
| `3` | Withdraw money | Amount > 0. Rejected if the balance is too low |
| `4` | Check balance | – |
| `5` | Add interest | Savings: 5%, checking: 2%. **At most once per calendar month** |
| `0` | Exit | – |

Technical highlights:

- **Exact money arithmetic:** `BigDecimal` in Java and `NUMERIC(15,2)` in the database (no floating-point errors).
- **Input validation:** invalid amounts and account numbers are rejected. Non-numeric input is asked again and does not crash the program. Both `10.50` and `10,50` are accepted.
- **Custom exceptions:** business errors (`AccountNotFoundException`, `InsufficientFundsException`, …) are separate from technical database errors (`DataAccessException`).
- **Optimistic locking:** a `version` column stops lost updates when two processes change the same account at the same time.
- **SQL injection safe:** all queries use `PreparedStatement` parameters.
- **No credentials in source code:** the database settings come from environment variables.
- **Tests:** 54 JUnit 5 tests (unit, console and PostgreSQL integration tests).

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 17 | Application language (records, switch expressions, `BigDecimal`, `java.time`) |
| PostgreSQL | Data storage |
| JDBC + PostgreSQL JDBC Driver 42.7.1 | Database access |
| Maven | Build, dependencies, running the app (`exec-maven-plugin`) |
| JUnit 5 | Unit and integration tests |

## Architecture

```mermaid
flowchart TD
    U[User - terminal] --> UI[BankApp<br/>console UI]
    UI --> S[BankService<br/>business operations]
    S --> M[Account / SavingAccount / CheckingAccount<br/>domain rules]
    S --> R[AccountRepository<br/>interface]
    R --> J[JdbcAccountRepository<br/>JDBC + optimistic locking]
    J --> C[DatabaseConfig<br/>environment variables]
    J --> D[(PostgreSQL<br/>accounts)]
```

| Layer | Classes | Responsibility |
|---|---|---|
| UI | `BankApp` | Menu, reading and parsing input, printing results and errors |
| Service | `BankService` | Use cases: load the account → apply the rule → save → return the result |
| Model | `Account`, `SavingAccount`, `CheckingAccount`, `AccountType` | Balance and interest rules (no I/O) |
| Repository | `AccountRepository`, `JdbcAccountRepository` | SQL queries, mapping rows to objects, translating SQL errors |
| Config | `DatabaseConfig` | Connection settings from environment variables |
| Exception | `BankException` and its subclasses, `DataAccessException` | Business and technical errors |

**Example: deposit request**

1. `BankApp.deposit()` reads the account number and calls `BankService.getAccount()`.
2. `JdbcAccountRepository.findByAccountNumber()` runs a `SELECT` and builds a `SavingAccount` or `CheckingAccount`.
3. The user enters an amount, and `BankService.deposit()` calls `Account.deposit()`, which validates the amount.
4. `JdbcAccountRepository.update()` runs `UPDATE … WHERE account_number = ? AND version = ?`.
5. Only after the save succeeds does `BankApp` print the new balance.

## Project Structure

```
├── db/
│   └── schema.sql                     # Database table definition
├── src/main/java/aze/edu/itbrains/
│   ├── BankApp.java                   # Entry point + console UI
│   ├── config/DatabaseConfig.java
│   ├── exception/                     # BankException, ValidationException, AccountNotFoundException, ...
│   ├── model/                         # Account, SavingAccount, CheckingAccount, AccountType
│   ├── repository/                    # AccountRepository, JdbcAccountRepository
│   └── service/BankService.java
├── src/test/java/aze/edu/itbrains/    # JUnit 5 tests
└── pom.xml
```

## Database Design

One table, defined in [`db/schema.sql`](db/schema.sql):

| Column | Type | Constraint |
|---|---|---|
| `account_number` | `VARCHAR(20)` | Primary key |
| `balance` | `NUMERIC(15,2)` | `NOT NULL`, `CHECK (balance >= 0)` |
| `account_type` | `VARCHAR(10)` | `NOT NULL`, `'saving'` or `'checking'` |
| `last_interest_date` | `DATE` | Date interest was last applied (nullable) |
| `version` | `BIGINT` | Optimistic locking counter, default `0` |

## Installation and Setup

### Prerequisites

- JDK 17 or newer
- Maven 3.9+
- PostgreSQL

### 1. Create the database

```bash
createdb BankApp
psql -d BankApp -f db/schema.sql
```

### 2. Configuration

The connection is configured with environment variables:

| Variable | Required | Default |
|---|---|---|
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/BankApp` |
| `DB_USER` | no | `postgres` |
| `DB_PASSWORD` | **yes** | – |

```bash
# Linux / macOS
export DB_PASSWORD=your_password

# Windows (PowerShell)
$env:DB_PASSWORD="your_password"
```

In IntelliJ IDEA, set the variables under **Run → Edit Configurations → Environment variables**.

## Running the Application

```bash
mvn compile exec:java
```

Or run `aze.edu.itbrains.BankApp` from your IDE.

## Testing

```bash
mvn test
```

This runs the unit and console tests. They use an in-memory repository, so no database is needed.

The PostgreSQL integration tests (`JdbcAccountRepositoryIntegrationTest`) run only when `TEST_DB_URL` is set. Use a separate test database. The tests create the table if needed and delete only the rows they insert.

```bash
createdb BankAppTest
TEST_DB_URL=jdbc:postgresql://localhost:5432/BankAppTest \
TEST_DB_USER=postgres TEST_DB_PASSWORD=your_password \
mvn test
```

## Future Improvements

- Transaction history table and money transfers between accounts
- Database migrations with Flyway
- REST API with Spring Boot and Spring Data JPA
- Docker Compose setup for the app and PostgreSQL
- Testcontainers for integration tests
