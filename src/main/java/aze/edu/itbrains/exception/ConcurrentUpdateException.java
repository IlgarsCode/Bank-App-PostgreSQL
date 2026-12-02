package aze.edu.itbrains.exception;

/**
 * Thrown when an account was changed by someone else between reading and saving it (optimistic locking).
 */
public class ConcurrentUpdateException extends BankException {

    public ConcurrentUpdateException(String accountNumber) {
        super("Hesab " + accountNumber + " eyni anda başqa əməliyyatla dəyişdirildi. Zəhmət olmasa yenidən cəhd edin.");
    }
}
