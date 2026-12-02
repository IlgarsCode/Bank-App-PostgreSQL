package aze.edu.itbrains.exception;

import java.math.BigDecimal;

public class InsufficientFundsException extends BankException {

    public InsufficientFundsException(BigDecimal balance) {
        super("Yetərli balans yoxdur. Cari balans: " + balance.toPlainString() + " AZN");
    }
}
