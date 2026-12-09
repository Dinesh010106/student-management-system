package sms.service;

/**
 * The answer to "did it work?" - returned by every {@link StudentService} method.
 *
 * <p>Why not just return a boolean, or throw exceptions?</p>
 * <ul>
 *   <li>A {@code boolean} cannot explain <i>why</i> something failed.</li>
 *   <li>Exceptions are for the <i>unexpected</i>. "You left the email blank"
 *       is an expected outcome, not an exceptional one.</li>
 *   <li>With a Result the GUI code stays flat and readable:</li>
 * </ul>
 *
 * <pre>
 * Result&lt;Student&gt; result = service.addStudent(student);
 * if (result.isSuccess()) {
 *     toast.success(result.getMessage());   // "Student STU0006 saved successfully."
 * } else {
 *     toast.error(result.getMessage());     // "Email address is not valid."
 * }
 * </pre>
 *
 * <p>Immutable: once created, a Result never changes.</p>
 *
 * @param <T> type of payload on success (use {@code Void} when there is none)
 */
public final class Result<T> {

    private final boolean success;
    private final String message;
    private final T data;

    private Result(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    /** Success with payload, e.g. the saved Student (with its generated ID). */
    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(true, message, data);
    }

    /** Success without payload. */
    public static Result<Void> ok(String message) {
        return new Result<>(true, message, null);
    }

    /** Failure with a user-facing reason. */
    public static <T> Result<T> fail(String message) {
        return new Result<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isFailure() {
        return !success;
    }

    public String getMessage() {
        return message;
    }

    /**
     * The payload of a successful result.
     *
     * @throws IllegalStateException if called on a failure - that is a
     *         programming mistake (check {@link #isSuccess()} first)
     */
    public T getData() {
        if (!success) {
            throw new IllegalStateException("Result has no data because it failed: " + message);
        }
        return data;
    }

    /** Payload or a fallback when the result failed / has none. */
    public T getDataOr(T fallback) {
        return success && data != null ? data : fallback;
    }

    @Override
    public String toString() {
        return (success ? "OK: " : "FAILED: ") + message;
    }
}
