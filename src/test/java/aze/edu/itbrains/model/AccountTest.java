package aze.edu.itbrains.model;

import aze.edu.itbrains.exception.InsufficientFundsException;
import aze.edu.itbrains.exception.InterestAlreadyAppliedException;
import aze.edu.itbrains.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private static Account saving(String balance) {
        return Account.of(AccountType.SAVING, "AZ001", new BigDecimal(balance), null, 0);
    }

    private static Account checking(String balance) {
        return Account.of(AccountType.CHECKING, "CH001", new BigDecimal(balance), null, 0);
    }

    @Test
    void factoryCreatesCorrectSubclass() {
        assertInstanceOf(SavingAccount.class, saving("0"));
        assertInstanceOf(CheckingAccount.class, checking("0"));
    }

    @Test
    void depositIncreasesBalance() {
        Account account = saving("1000");
        account.deposit(new BigDecimal("500"));
        assertEquals(new BigDecimal("1500.00"), account.getBalance());
    }

    @Test
    void moneyArithmeticIsExact() {
        Account account = checking("0");
        account.deposit(new BigDecimal("0.1"));
        account.deposit(new BigDecimal("0.2"));
        assertEquals(new BigDecimal("0.30"), account.getBalance());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.01", "0.001", "10000000000000"})
    void depositRejectsInvalidAmounts(String amount) {
        Account account = saving("100");
        assertThrows(ValidationException.class, () -> account.deposit(new BigDecimal(amount)));
        assertEquals(new BigDecimal("100.00"), account.getBalance());
    }

    @Test
    void depositRejectsNull() {
        assertThrows(ValidationException.class, () -> saving("100").deposit(null));
    }

    @Test
    void depositRejectsBalanceAboveMaximum() {
        Account account = saving("9999999999999.00");
        assertThrows(ValidationException.class, () -> account.deposit(new BigDecimal("1.00")));
    }

    @Test
    void withdrawDecreasesBalance() {
        Account account = saving("1500");
        account.withdraw(new BigDecimal("200"));
        assertEquals(new BigDecimal("1300.00"), account.getBalance());
    }

    @Test
    void withdrawWholeBalanceIsAllowed() {
        Account account = saving("50");
        account.withdraw(new BigDecimal("50"));
        assertEquals(new BigDecimal("0.00"), account.getBalance());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-500", "1.234"})
    void withdrawRejectsInvalidAmounts(String amount) {
        Account account = checking("100");
        assertThrows(ValidationException.class, () -> account.withdraw(new BigDecimal(amount)));
        assertEquals(new BigDecimal("100.00"), account.getBalance());
    }

    @Test
    void withdrawRejectsInsufficientFunds() {
        Account account = checking("100");
        assertThrows(InsufficientFundsException.class, () -> account.withdraw(new BigDecimal("100.01")));
        assertEquals(new BigDecimal("100.00"), account.getBalance());
    }

    @Test
    void savingAccountGetsFivePercentInterest() {
        Account account = saving("1300");
        BigDecimal interest = account.applyInterest(TODAY);
        assertEquals(new BigDecimal("65.00"), interest);
        assertEquals(new BigDecimal("1365.00"), account.getBalance());
        assertEquals(TODAY, account.getLastInterestDate());
    }

    @Test
    void checkingAccountGetsTwoPercentInterest() {
        Account account = checking("1000");
        assertEquals(new BigDecimal("20.00"), account.applyInterest(TODAY));
        assertEquals(new BigDecimal("1020.00"), account.getBalance());
    }

    @Test
    void interestIsRoundedToTwoDecimals() {
        Account account = checking("0.30");
        assertEquals(new BigDecimal("0.01"), account.applyInterest(TODAY));
        assertEquals(new BigDecimal("0.31"), account.getBalance());
    }

    @Test
    void interestCanOnlyBeAppliedOncePerMonth() {
        Account account = saving("1000");
        account.applyInterest(TODAY);
        assertThrows(InterestAlreadyAppliedException.class, () -> account.applyInterest(TODAY.plusDays(20)));
        assertEquals(new BigDecimal("1050.00"), account.getBalance());
    }

    @Test
    void interestCanBeAppliedAgainNextMonth() {
        Account account = saving("1000");
        account.applyInterest(TODAY);
        account.applyInterest(TODAY.plusMonths(1));
        assertEquals(new BigDecimal("1102.50"), account.getBalance());
    }
}
