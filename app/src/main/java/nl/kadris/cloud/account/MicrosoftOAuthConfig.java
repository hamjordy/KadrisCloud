package nl.kadris.cloud.account;

/** Configuration for a Microsoft identity public client. */
public final class MicrosoftOAuthConfig {
    private final String clientId;
    private final String redirectUri;
    private final String authority;
    private final String scope;

    public MicrosoftOAuthConfig(String clientId, String redirectUri,
                                String authority, String scope) {
        this.clientId = require(clientId, "clientId");
        this.redirectUri = require(redirectUri, "redirectUri");
        this.authority = require(authority, "authority");
        this.scope = require(scope, "scope");
        if (!this.authority.startsWith("https://")) {
            throw new IllegalArgumentException("Microsoft authority must use HTTPS");
        }
        if (!this.authority.endsWith("/")) {
            throw new IllegalArgumentException("Microsoft authority must end with /");
        }
        if (this.redirectUri.contains("#")) {
            throw new IllegalArgumentException("Redirect URI must not contain a fragment");
        }
    }

    public String getClientId() { return clientId; }
    public String getRedirectUri() { return redirectUri; }
    public String getAuthority() { return authority; }
    public String getScope() { return scope; }

    private static String require(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
