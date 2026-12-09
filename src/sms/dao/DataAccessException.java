package sms.dao;

/**
 * Unchecked wrapper around {@link java.sql.SQLException}.
 *
 * <p>Why wrap it? Java forces you to handle {@code SQLException} everywhere,
 * which would pollute the service and GUI layers with try/catch noise.
 * By converting it once, at the DAO boundary, the rest of the app stays
 * clean - and the error still travels with its original cause, so you can
 * print the real MySQL message while debugging.</p>
 *
 * <p>It extends {@link RuntimeException}, so it does not need to be declared
 * in every method signature.</p>
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
