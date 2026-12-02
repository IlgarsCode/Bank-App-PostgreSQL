package aze.edu.itbrains.repository;

import aze.edu.itbrains.config.DatabaseConfig;
import aze.edu.itbrains.exception.AccountAlreadyExistsException;
import aze.edu.itbrains.exception.ConcurrentUpdateException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.model.AccountType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test against a real PostgreSQL database. Runs only when TEST_DB_URL is set, e.g.
 * <pre>
 * TEST_DB_URL=jdbc:postgresql://localhost:5432/BankAppTest TEST_DB_USER=postgres TEST_DB_PASSWORD=... mvn test
 * </pre>
 * The test creates the table if needed (db/schema.sql) and deletes only the rows it inserted.
 */
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class JdbcAccountRepositoryIntegrationTest {

    private static DatabaseConfig config;
    private static JdbcAccountRepository repository;

    private final String prefix = "IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();

    @BeforeAll
    static void createSchema() throws Exception {
        config = new DatabaseConfig(
                System.getenv("TEST_DB_URL"),
                System.getenv().getOrDefault("TEST_DB_USER", DatabaseConfig.DEFAULT_USER),
                System.getenv().getOrDefault("TEST_DB_PASSWORD", ""));
        repository = new JdbcAccountRepository(config);
        try (Connection conn = config.getConnection(); Statement st = conn.createStatement()) {
            st.execute(Files.readString(Path.of("db/schema.sql")));
        }
    }

    @AfterEach
    void deleteTestRows() throws Exception {
        try (Connection conn = config.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM accounts WHERE account_number LIKE ?")) {
            ps.setString(1, prefix + "%");
            ps.executeUpdate();
        }
    }

    @Test
    void saveAndFindRoundTrip() {
        String number = prefix + "A";
        repository.save(Account.of(AccountType.SAVING, number, new BigDecimal("0.30"), null, 0));

        Account found = repository.findByAccountNumber(number).orElseThrow();
        assertEquals(AccountType.SAVING, found.getType());
        assertEquals(new BigDecimal("0.30"), found.getBalance());
        assertEquals(0, found.getVersion());
        assertTrue(repository.existsByAccountNumber(number));
    }

    @Test
    void findMissingAccountReturnsEmpty() {
        assertTrue(repository.findByAccountNumber(prefix + "X").isEmpty());
        assertFalse(repository.existsByAccountNumber(prefix + "X"));
    }

    @Test
    void duplicateAccountNumberIsRejected() {
        String number = prefix + "B";
        repository.save(Account.of(AccountType.SAVING, number, BigDecimal.TEN, null, 0));
        assertThrows(AccountAlreadyExistsException.class,
                () -> repository.save(Account.of(AccountType.CHECKING, number, BigDecimal.ONE, null, 0)));
    }

    @Test
    void updateStoresBalanceAndInterestDateAndIncrementsVersion() {
        String number = prefix + "C";
        repository.save(Account.of(AccountType.SAVING, number, new BigDecimal("1000"), null, 0));

        Account account = repository.findByAccountNumber(number).orElseThrow();
        account.applyInterest(LocalDate.of(2026, 12, 2));
        repository.update(account);

        Account reloaded = repository.findByAccountNumber(number).orElseThrow();
        assertEquals(new BigDecimal("1050.00"), reloaded.getBalance());
        assertEquals(LocalDate.of(2026, 12, 2), reloaded.getLastInterestDate());
        assertEquals(1, reloaded.getVersion());
    }

    @Test
    void staleUpdateIsRejected() {
        String number = prefix + "D";
        repository.save(Account.of(AccountType.CHECKING, number, new BigDecimal("100"), null, 0));

        Account first = repository.findByAccountNumber(number).orElseThrow();
        Account second = repository.findByAccountNumber(number).orElseThrow();
        first.deposit(new BigDecimal("50"));
        repository.update(first);

        second.withdraw(new BigDecimal("100"));
        assertThrows(ConcurrentUpdateException.class, () -> repository.update(second));
        assertEquals(new BigDecimal("150.00"),
                repository.findByAccountNumber(number).orElseThrow().getBalance());
    }
}
