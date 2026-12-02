package aze.edu.itbrains.service;

import aze.edu.itbrains.exception.AccountAlreadyExistsException;
import aze.edu.itbrains.exception.AccountNotFoundException;
import aze.edu.itbrains.exception.InsufficientFundsException;
import aze.edu.itbrains.exception.InterestAlreadyAppliedException;
import aze.edu.itbrains.exception.ValidationException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.model.AccountType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private InMemoryAccountRepository repository;
    private BankService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAccountRepository();
        service = new BankService(repository, CLOCK);
    }

    @Test
    void openAccountStoresAccount() {
        Account account = service.openAccount("  AZ001 ", AccountType.SAVING, new BigDecimal("1000"));

        assertEquals("AZ001", account.getAccountNumber());
        Account stored = repository.stored("AZ001");
        assertEquals(AccountType.SAVING, stored.getType());
        assertEquals(new BigDecimal("1000.00"), stored.getBalance());
        assertNull(stored.getLastInterestDate());
    }

    @Test
    void openAccountAllowsZeroInitialBalance() {
        assertEquals(new BigDecimal("0.00"),
                service.openAccount("AZ002", AccountType.CHECKING, BigDecimal.ZERO).getBalance());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "AB", "AZ-001", "ÇÖ123", "ABCDEFGHIJKLMNOPQRSTU"})
    void openAccountRejectsInvalidAccountNumbers(String accountNumber) {
        assertThrows(ValidationException.class,
                () -> service.openAccount(accountNumber, AccountType.SAVING, BigDecimal.TEN));
    }

    @Test
    void openAccountRejectsNegativeInitialBalance() {
        assertThrows(ValidationException.class,
                () -> service.openAccount("NEG01", AccountType.CHECKING, new BigDecimal("-300")));
        assertNull(repository.stored("NEG01"));
    }

    @Test
    void openAccountRejectsMissingType() {
        assertThrows(ValidationException.class, () -> service.openAccount("AZ003", null, BigDecimal.TEN));
    }

    @Test
    void openAccountRejectsDuplicateNumber() {
        service.openAccount("AZ001", AccountType.SAVING, BigDecimal.TEN);
        assertThrows(AccountAlreadyExistsException.class,
                () -> service.openAccount("AZ001", AccountType.CHECKING, BigDecimal.ONE));
        assertEquals(AccountType.SAVING, repository.stored("AZ001").getType());
    }

    @Test
    void operationsOnUnknownAccountFail() {
        assertThrows(AccountNotFoundException.class, () -> service.getAccount("NOPE1"));
        assertThrows(AccountNotFoundException.class, () -> service.deposit("NOPE1", BigDecimal.TEN));
        assertThrows(AccountNotFoundException.class, () -> service.withdraw("NOPE1", BigDecimal.TEN));
        assertThrows(AccountNotFoundException.class, () -> service.applyInterest("NOPE1"));
    }

    @Test
    void depositAndWithdrawArePersisted() {
        service.openAccount("AZ001", AccountType.SAVING, new BigDecimal("1000"));

        service.deposit("AZ001", new BigDecimal("500"));
        service.withdraw("AZ001", new BigDecimal("200"));

        assertEquals(new BigDecimal("1300.00"), repository.stored("AZ001").getBalance());
        assertEquals(2, repository.getUpdateCount());
    }

    @Test
    void rejectedWithdrawalIsNotPersisted() {
        service.openAccount("CH001", AccountType.CHECKING, new BigDecimal("100"));

        assertThrows(InsufficientFundsException.class, () -> service.withdraw("CH001", new BigDecimal("500")));
        assertThrows(ValidationException.class, () -> service.withdraw("CH001", new BigDecimal("-500")));
        assertThrows(ValidationException.class, () -> service.deposit("CH001", new BigDecimal("-1000")));

        assertEquals(new BigDecimal("100.00"), repository.stored("CH001").getBalance());
        assertEquals(0, repository.getUpdateCount());
    }

    @Test
    void applyInterestPersistsBalanceAndDate() {
        service.openAccount("AZ001", AccountType.SAVING, new BigDecimal("1300"));

        BankService.InterestResult result = service.applyInterest("AZ001");

        assertEquals(new BigDecimal("65.00"), result.interest());
        Account stored = repository.stored("AZ001");
        assertEquals(new BigDecimal("1365.00"), stored.getBalance());
        assertEquals(LocalDate.of(2026, 12, 2), stored.getLastInterestDate());
    }

    @Test
    void applyInterestTwiceInSameMonthFails() {
        service.openAccount("AZ001", AccountType.SAVING, new BigDecimal("1000"));
        service.applyInterest("AZ001");

        assertThrows(InterestAlreadyAppliedException.class, () -> service.applyInterest("AZ001"));
        assertEquals(new BigDecimal("1050.00"), repository.stored("AZ001").getBalance());
    }
}
