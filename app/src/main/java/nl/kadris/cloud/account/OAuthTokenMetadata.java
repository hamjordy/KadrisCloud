package nl.kadris.cloud.account;

/** Non-secret metadata describing a Microsoft OAuth token response. */
public final class OAuthTokenMetadata {
    private final String tokenType;
    private final String scope;
    private final long receivedAtEpochMillis;
    private final long expiresAtEpochMillis;

    public OAuthTokenMetadata(String tokenType, String scope, long receivedAtEpochMillis,
                              long expiresInSeconds) {
        if (receivedAtEpochMillis <= 0L) throw new IllegalArgumentException("receivedAt must be positive");
        if (expiresInSeconds <= 0L) throw new IllegalArgumentException("expiresIn must be positive");
        if (expiresInSeconds > (Long.MAX_VALUE - receivedAtEpochMillis) / 1000L) {
            throw new IllegalArgumentException("token expiry overflows");
        }
        this.tokenType = tokenType == null || tokenType.trim().isEmpty() ? "Bearer" : tokenType.trim();
        this.scope = scope == null ? "" : scope.trim();
        this.receivedAtEpochMillis = receivedAtEpochMillis;
        this.expiresAtEpochMillis = receivedAtEpochMillis + expiresInSeconds * 1000L;
    }

    public String getTokenType() { return tokenType; }
    public String getScope() { return scope; }
    public long getReceivedAtEpochMillis() { return receivedAtEpochMillis; }
    public long getExpiresAtEpochMillis() { return expiresAtEpochMillis; }
    public boolean isExpired(long nowEpochMillis) { return nowEpochMillis >= expiresAtEpochMillis; }
    public boolean expiresSoon(long nowEpochMillis, long safetyWindowMillis) {
        return safetyWindowMillis < 0L || nowEpochMillis >= expiresAtEpochMillis - safetyWindowMillis;
    }
}
