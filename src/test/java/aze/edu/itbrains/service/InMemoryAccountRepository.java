package aze.edu.itbrains.service;

import aze.edu.itbrains.exception.AccountAlreadyExistsException;
import aze.edu.itbrains.exception.ConcurrentUpdateException;
import aze.edu.itbrains.model.Account;
import aze.edu.itbrains.repository.AccountRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Test double that behaves like the database: it stores copies and uses optimistic locking.
 */
public class InMemoryAccountRepository implements AccountRepository {

    private final Map<String, Account> accounts = new HashMap<>();
    private int updateCount;

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        return Optional.ofNullable(accounts.get(accountNumber)).map(a -> copy(a, a.getVersion()));
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        return accounts.containsKey(accountNumber);
    }

    @Override
    public void save(Account account) {
        if (accounts.containsKey(account.getAccountNumber())) {
            throw new AccountAlreadyExistsException(account.getAccountNumber());
        }
        accounts.put(account.getAccountNumber(), copy(account, account.getVersion()));
    }

    @Override
    public void update(Account account) {
        Account stored = accounts.get(account.getAccountNumber());
        if (stored == null || stored.getVersion() != account.getVersion()) {
            throw new ConcurrentUpdateException(account.getAccountNumber());
        }
        accounts.put(account.getAccountNumber(), copy(account, account.getVersion() + 1));
        updateCount++;
    }

    public Account stored(String accountNumber) {
        return accounts.get(accountNumber);
    }

    public int getUpdateCount() {
        return updateCount;
    }

    private static Account copy(Account a, long version) {
        return Account.of(a.getType(), a.getAccountNumber(), a.getBalance(), a.getLastInterestDate(), version);
    }
}
