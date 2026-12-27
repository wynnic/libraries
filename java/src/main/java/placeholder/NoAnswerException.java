package placeholder;

/** Nothing that we can read came back: there is no connection, or something else than the API answered. The cause says more. */
public final class NoAnswerException extends RuntimeException {
    NoAnswerException(String message, Throwable cause) {
        super(message, cause);
    }
}
