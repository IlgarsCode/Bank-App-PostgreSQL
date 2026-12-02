package aze.edu.itbrains.service;

import aze.edu.itbrains.exception.AccountAlreadyExistsException;
import aze.edu.itbrains.exception.AccountNotFoundException;
import aze.edu.itbrains.exception.ValidationException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.model.AccountType;
import aze.edu.itbrains.repository.AccountRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Business operations of the bank.
 * <p>
 * Every operation reads the account fresh from the repository, changes it, and saves it. The change is only
 * reported to the caller after it has been saved, so the database is always the source of truth.
 */
public class BankService {

    private static final Pattern ACCOUNT_NUMBER_PATTERN = Pattern.compile("[A-Za-z0-9]{3,20}");

    private final AccountRepository repository;
    private final Clock clock;

    public BankService(AccountRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Checks that a new account can be opened with this number (valid format and not used yet).
     *
     * @return the normalized account number
     */
    public String requireAvailableAccountNumber(String accountNumber) {
        String number = normalize(accountNumber);
        if (!ACCOUNT_NUMBER_PATTERN.matcher(number).matches()) {
            throw new ValidationException("Hesab nömrəsi 3-20 simvol olmalı və yalnız hərf və rəqəmlərdən ibarət olmalıdır.");
        }
        if (repository.existsByAccountNumber(number)) {
            throw new AccountAlreadyExistsException(number);
        }
        return number;
    }

    public Account openAccount(String accountNumber, AccountType type, BigDecimal initialBalance) {
        String number = requireAvailableAccountNumber(accountNumber);
        if (type == null) {
            throw new ValidationException("Hesab tipi seçilməyib.");
        }
        if (initialBalance == null || initialBalance.signum() < 0) {
            throw new ValidationException("Başlanğıc balans mənfi ola bilməz.");
        }
        if (initialBalance.signum() > 0) {
            Account.requireValidAmount(initialBalance);
        }
        Account account = Account.of(type, number, initialBalance, null, 0);
        repository.save(account);
        return account;
    }

    public Account getAccount(String accountNumber) {
        String number = normalize(accountNumber);
        return repository.findByAccountNumber(number)
                .orElseThrow(() -> new AccountNotFoundException(number));
    }

    public Account deposit(String accountNumber, BigDecimal amount) {
        Account account = getAccount(accountNumber);
        account.deposit(amount);
        repository.update(account);
        return account;
    }

    public Account withdraw(String accountNumber, BigDecimal amount) {
        Account account = getAccount(accountNumber);
        account.withdraw(amount);
        repository.update(account);
        return account;
    }

    public InterestResult applyInterest(String accountNumber) {
        Account account = getAccount(accountNumber);
        BigDecimal interest = account.applyInterest(LocalDate.now(clock));
        repository.update(account);
        return new InterestResult(account, interest);
    }

    private static String normalize(String accountNumber) {
        return accountNumber == null ? "" : accountNumber.trim();
    }

    /**
     * Result of {@link #applyInterest(String)}.
     */
    public record InterestResult(Account account, BigDecimal interest) {
    }
}
