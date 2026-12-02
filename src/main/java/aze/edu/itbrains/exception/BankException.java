package aze.edu.itbrains.exception;

/**
 * Base class for business-rule errors. The message is meant to be shown to the user.
 */
public class BankException extends RuntimeException {

    public BankException(String message) {
        super(message);
    }
}
