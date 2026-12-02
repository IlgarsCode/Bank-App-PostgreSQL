package aze.edu.itbrains.exception;

public class AccountAlreadyExistsException extends BankException {

    public AccountAlreadyExistsException(String accountNumber) {
        super("Bu nömrə ilə hesab artıq mövcuddur: " + accountNumber);
    }
}
