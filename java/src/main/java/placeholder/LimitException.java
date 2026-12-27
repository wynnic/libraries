package placeholder;

/** You are at a limit, and the wait is longer than you allow or didn't help. */
public final class LimitException extends ApiException {
    LimitException(String type, int status, String detail, String requestId, Long seconds) {
        super(type, status, detail, requestId, seconds);
    }
}
