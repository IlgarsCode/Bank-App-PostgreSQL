package aze.edu.itbrains.model;

import aze.edu.itbrains.exception.InsufficientFundsException;
import aze.edu.itbrains.exception.InterestAlreadyAppliedException;
import aze.edu.itbrains.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Base class for bank accounts. Holds the balance rules shared by all account types.
 * <p>
 * Money is represented with {@link BigDecimal} (2 decimal places) to avoid floating-point rounding errors.
 * This class contains no console or database code.
 */
public abstract class Account {

    public static final int MONEY_SCALE = 2;

    /** Largest value that fits in the {@code NUMERIC(15, 2)} balance column. */
    public static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999999.99");

    private final String accountNumber;
    private BigDecimal balance;
    private LocalDate lastInterestDate;
    private final long version;

    protected Account(String accountNumber, BigDecimal balance, LocalDate lastInterestDate, long version) {
        this.accountNumber = Objects.requireNonNull(accountNumber, "accountNumber");
        this.balance = Objects.requireNonNull(balance, "balance").setScale(MONEY_SCALE, RoundingMode.HALF_EVEN);
        this.lastInterestDate = lastInterestDate;
        this.version = version;
    }

    /**
     * Creates an account of the given type.
     */
    public static Account of(AccountType type, String accountNumber, BigDecimal balance,
                             LocalDate lastInterestDate, long version) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case SAVING -> new SavingAccount(accountNumber, balance, lastInterestDate, version);
            case CHECKING -> new CheckingAccount(accountNumber, balance, lastInterestDate, version);
        };
    }

    public void deposit(BigDecimal amount) {
        requireValidAmount(amount);
        BigDecimal newBalance = balance.add(amount);
        if (newBalance.compareTo(MAX_BALANCE) > 0) {
            throw new ValidationException("Balans icazə verilən maksimum həddi keçir.");
        }
        balance = newBalance;
    }

    public void withdraw(BigDecimal amount) {
        requireValidAmount(amount);
        if (amount.compareTo(balance) > 0) {
            throw new InsufficientFundsException(balance);
        }
        balance = balance.subtract(amount);
    }

    /**
     * Adds interest to the balance. Interest can be applied at most once per calendar month.
     *
     * @param today the current date
     * @return the interest that was added
     */
    public BigDecimal applyInterest(LocalDate today) {
        Objects.requireNonNull(today, "today");
        if (lastInterestDate != null && YearMonth.from(lastInterestDate).equals(YearMonth.from(today))) {
            throw new InterestAlreadyAppliedException(lastInterestDate);
        }
        BigDecimal interest = balance.max(BigDecimal.ZERO)
                .multiply(getInterestRate())
                .setScale(MONEY_SCALE, RoundingMode.HALF_EVEN);
        balance = balance.add(interest);
        lastInterestDate = today;
        return interest;
    }

    /**
     * Checks that an amount is positive and has at most 2 decimal places.
     */
    public static void requireValidAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Məbləğ müsbət olmalıdır.");
        }
        if (amount.stripTrailingZeros().scale() > MONEY_SCALE) {
            throw new ValidationException("Məbləğ ən çox " + MONEY_SCALE + " onluq rəqəmdən ibarət ola bilər.");
        }
        if (amount.compareTo(MAX_BALANCE) > 0) {
            throw new ValidationException("Məbləğ çox böyükdür.");
        }
    }

    public abstract AccountType getType();

    /**
     * Interest rate applied by {@link #applyInterest(LocalDate)}, e.g. {@code 0.05} for 5%.
     */
    public abstract BigDecimal getInterestRate();

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public LocalDate getLastInterestDate() {
        return lastInterestDate;
    }

    /**
     * Version used for optimistic locking when the account is saved.
     */
    public long getVersion() {
        return version;
    }
}
