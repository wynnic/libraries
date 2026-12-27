package placeholder;

/** The API answered, and said no. */
public class ApiException extends RuntimeException {
    private final String type;
    private final int status;
    private final String detail;
    private final String requestId;
    private final Long seconds;

    ApiException(String type, int status, String detail, String requestId, Long seconds) {
        super(detail);
        this.type = type;
        this.status = status;
        this.detail = detail;
        this.requestId = requestId;
        this.seconds = seconds;
    }

    /** What kind of problem it is, for a program to compare, such as {@code /errors#unknown-guild}. New ones can appear. It is {@code about:blank} when the answer didn't say. */
    public String type() {
        return type;
    }

    /** The HTTP status, such as 404. */
    public int status() {
        return status;
    }

    /** What went wrong this time, for a person to read. */
    public String detail() {
        return detail;
    }

    /** The ID of this request. Name it when you report a problem. Null when the answer had none. */
    public String requestId() {
        return requestId;
    }

    /** How long to wait before you ask again. Null when the answer didn't say. */
    public Long seconds() {
        return seconds;
    }
}
