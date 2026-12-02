package aze.edu.itbrains.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SavingAccount extends Account {

    private static final BigDecimal INTEREST_RATE = new BigDecimal("0.05");

    public SavingAccount(String accountNumber, BigDecimal balance, LocalDate lastInterestDate, long version) {
        super(accountNumber, balance, lastInterestDate, version);
    }

    @Override
    public AccountType getType() {
        return AccountType.SAVING;
    }

    @Override
    public BigDecimal getInterestRate() {
        return INTEREST_RATE;
    }
}
