package deploypia.schemas;

public final class UploadToken {
    public final String token, folder, expiresAt;
    public final Long maxBytes;
    public final long uses;

    public UploadToken(String token, String folder, Long maxBytes, long uses, String expiresAt) {
        this.token = token; this.folder = folder; this.maxBytes = maxBytes; this.uses = uses; this.expiresAt = expiresAt;
    }
}
