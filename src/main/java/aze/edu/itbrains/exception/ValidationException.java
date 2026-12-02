package aze.edu.itbrains.exception;

/**
 * Thrown when user input (amount, account number, ...) is invalid.
 */
public class ValidationException extends BankException {

    public ValidationException(String message) {
        super(message);
    }
}
