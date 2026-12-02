package aze.edu.itbrains.model;

import java.util.Optional;

/**
 * Supported account types and the value each one is stored as in the database.
 */
public enum AccountType {

    SAVING("saving"),
    CHECKING("checking");

    private final String dbValue;

    AccountType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    /**
     * Finds the type for a database value or user input such as {@code "saving"} (case-insensitive).
     */
    public static Optional<AccountType> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        for (AccountType type : values()) {
            if (type.dbValue.equalsIgnoreCase(trimmed)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
