package aze.edu.itbrains.exception;

/**
 * Technical database error (connection failure, SQL error, ...). Wraps the original {@link java.sql.SQLException}.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
