package aze.edu.itbrains.repository;

import aze.edu.itbrains.config.DatabaseConfig;
import aze.edu.itbrains.exception.AccountAlreadyExistsException;
import aze.edu.itbrains.exception.ConcurrentUpdateException;
import aze.edu.itbrains.exception.DataAccessException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.model.AccountType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link AccountRepository} implementation using plain JDBC and PostgreSQL.
 * All queries use {@link PreparedStatement} parameters (no string concatenation).
 */
public class JdbcAccountRepository implements AccountRepository {

    private static final String SELECT_BY_NUMBER =
            "SELECT account_number, balance, account_type, last_interest_date, version "
                    + "FROM accounts WHERE account_number = ?";
    private static final String EXISTS_BY_NUMBER =
            "SELECT 1 FROM accounts WHERE account_number = ?";
    private static final String INSERT =
            "INSERT INTO accounts (account_number, balance, account_type, last_interest_date, version) "
                    + "VALUES (?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE accounts SET balance = ?, last_interest_date = ?, version = version + 1 "
                    + "WHERE account_number = ? AND version = ?";

    /** PostgreSQL SQLSTATE for unique constraint violations. */
    private static final String UNIQUE_VIOLATION = "23505";

    private final DatabaseConfig databaseConfig;

    public JdbcAccountRepository(DatabaseConfig databaseConfig) {
        this.databaseConfig = Objects.requireNonNull(databaseConfig, "databaseConfig");
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_NUMBER)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Hesab oxunarkən verilənlər bazası xətası baş verdi.", e);
        }
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_BY_NUMBER)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Hesab yoxlanılarkən verilənlər bazası xətası baş verdi.", e);
        }
    }

    @Override
    public void save(Account account) {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, account.getAccountNumber());
            ps.setBigDecimal(2, account.getBalance());
            ps.setString(3, account.getType().getDbValue());
            setDate(ps, 4, account.getLastInterestDate());
            ps.setLong(5, account.getVersion());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new AccountAlreadyExistsException(account.getAccountNumber());
            }
            throw new DataAccessException("Hesab yaradılarkən verilənlər bazası xətası baş verdi.", e);
        }
    }

    @Override
    public void update(Account account) {
        int updatedRows;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setBigDecimal(1, account.getBalance());
            setDate(ps, 2, account.getLastInterestDate());
            ps.setString(3, account.getAccountNumber());
            ps.setLong(4, account.getVersion());
            updatedRows = ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Balans yenilənərkən verilənlər bazası xətası baş verdi.", e);
        }
        if (updatedRows == 0) {
            throw new ConcurrentUpdateException(account.getAccountNumber());
        }
    }

    private static Account mapRow(ResultSet rs) throws SQLException {
        String accountNumber = rs.getString("account_number");
        String typeValue = rs.getString("account_type");
        AccountType type = AccountType.fromValue(typeValue)
                .orElseThrow(() -> new SQLException("Unknown account_type '" + typeValue + "' for account " + accountNumber));
        return Account.of(
                type,
                accountNumber,
                rs.getBigDecimal("balance"),
                rs.getObject("last_interest_date", LocalDate.class),
                rs.getLong("version"));
    }

    private static void setDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setObject(index, date);
        }
    }
}
