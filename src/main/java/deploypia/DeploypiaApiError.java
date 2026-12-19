package deploypia;

/** Thrown for every non-success answer, with the HTTP status and the raw response body. */
public class DeploypiaApiError extends RuntimeException {
    private final int status;
    private final String body;

    public DeploypiaApiError(String message, int status, String body) {
        super(message);
        this.status = status;
        this.body = body;
    }

    public int getStatus() { return status; }
    public String getBody() { return body; }
}
