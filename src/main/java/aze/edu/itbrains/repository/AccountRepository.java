package aze.edu.itbrains.repository;

import aze.edu.itbrains.model.Account;

import java.util.Optional;

/**
 * Persistence operations for accounts.
 */
public interface AccountRepository {

    Optional<Account> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    /**
     * Inserts a new account.
     *
     * @throws aze.edu.itbrains.exception.AccountAlreadyExistsException if the account number is already used
     */
    void save(Account account);

    /**
     * Saves the balance and interest date of an existing account.
     *
     * @throws aze.edu.itbrains.exception.ConcurrentUpdateException if the account was changed since it was read
     */
    void update(Account account);
}
