package nl.kadris.cloud.account;

import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Microsoft OAuth device-code flow for input-constrained devices such as Android TV.
 * This only obtains Microsoft identity/Xbox delegated tokens; it does not prove cloud-game entitlement.
 */
public final class MicrosoftDeviceCodeClient {
    public static final String DEFAULT_AUTHORITY =
        "https://login.microsoftonline.com/consumers/oauth2/v2.0/";
    public static final String DEFAULT_SCOPE =
        "openid profile offline_access xboxlive.signin xboxlive.offline_access";
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 20000;

    private final String clientId;
    private final String authority;
    private final String scope;

    public MicrosoftDeviceCodeClient(String clientId) {
        this(clientId, DEFAULT_AUTHORITY, DEFAULT_SCOPE);
    }

    public MicrosoftDeviceCodeClient(String clientId, String authority, String scope) {
        if (clientId == null || clientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Microsoft client ID is required");
        }
        if (authority == null || !authority.startsWith("https://") || !authority.endsWith("/")) {
            throw new IllegalArgumentException("Microsoft authority must be HTTPS and end with /");
        }
        if (scope == null || scope.trim().isEmpty()) {
            throw new IllegalArgumentException("OAuth scope is required");
        }
        this.clientId = clientId.trim();
        this.authority = authority;
        this.scope = scope.trim();
    }

    public DeviceCode requestDeviceCode() throws Exception {
        JSONObject json = post(authority + "devicecode",
            "client_id=" + enc(clientId) + "&scope=" + enc(scope));
        return DeviceCode.fromJson(json);
    }

    /** Poll once. The caller must wait at least DeviceCode.getIntervalSeconds() between calls. */
    public TokenResult pollToken(DeviceCode deviceCode) throws Exception {
        if (deviceCode == null || deviceCode.getDeviceCode().isEmpty()) {
            throw new IllegalArgumentException("A valid device-code response is required");
        }
        JSONObject json = post(authority + "token",
            "grant_type=" + enc("urn:ietf:params:oauth:grant-type:device_code")
                + "&client_id=" + enc(clientId)
                + "&device_code=" + enc(deviceCode.getDeviceCode()));
        if (json.has("error")) {
            return TokenResult.error(json.optString("error"),
                json.optString("error_description"));
        }
        String accessToken = json.optString("access_token", "");
        if (accessToken.isEmpty()) {
            return TokenResult.error("invalid_token_response",
                "Microsoft did not return an access token.");
        }
        return TokenResult.fromJson(json);
    }

    /** Refreshes a Microsoft OAuth access token. The caller must persist any rotated refresh token. */
    public TokenResult refreshAccessToken(String refreshToken, String grantedScope) throws Exception {
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            throw new IllegalArgumentException("A refresh token is required");
        }
        String requestedScope = grantedScope == null || grantedScope.trim().isEmpty()
            ? scope : grantedScope.trim();
        JSONObject json = post(authority + "token",
            "client_id=" + enc(clientId)
                + "&grant_type=" + enc("refresh_token")
                + "&refresh_token=" + enc(refreshToken)
                + "&scope=" + enc(requestedScope));
        if (json.has("error")) {
            return TokenResult.error(json.optString("error"), json.optString("error_description"));
        }
        return TokenResult.fromJson(json);
    }

    private static JSONObject post(String endpoint, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setDoOutput(true);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
            }
            int status = connection.getResponseCode();
            InputStream input = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
            if (input == null) throw new IllegalStateException("Microsoft returned HTTP " + status);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int count;
            try (InputStream stream = input) {
                while ((count = stream.read(chunk)) != -1) buffer.write(chunk, 0, count);
            }
            JSONObject json = new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
            if (status < 200 || status >= 300) {
                String error = json.optString("error", "http_" + status);
                String description = json.optString("error_description", "Microsoft returned HTTP " + status);
                JSONObject failure = new JSONObject();
                failure.put("error", error);
                failure.put("error_description", description);
                return failure;
            }
            return json;
        } finally {
            connection.disconnect();
        }
    }

    private static String enc(String value) throws Exception {
        return URLEncoder.encode(value, "UTF-8");
    }

    public static final class DeviceCode {
        private final String deviceCode;
        private final String userCode;
        private final String verificationUri;
        private final String message;
        private final long expiresInSeconds;
        private final long intervalSeconds;

        private DeviceCode(String deviceCode, String userCode, String verificationUri,
                           String message, long expiresInSeconds, long intervalSeconds) {
            this.deviceCode = deviceCode;
            this.userCode = userCode;
            this.verificationUri = verificationUri;
            this.message = message;
            this.expiresInSeconds = expiresInSeconds;
            this.intervalSeconds = intervalSeconds;
        }

        public static DeviceCode fromJson(JSONObject json) {
            if (json == null) throw new IllegalArgumentException("Device-code response is required");
            String device = json.optString("device_code", "");
            String user = json.optString("user_code", "");
            String uri = json.optString("verification_uri", "");
            if (device.isEmpty() || user.isEmpty() || !uri.startsWith("https://")) {
                throw new IllegalArgumentException("Microsoft returned an incomplete device-code response");
            }
            return new DeviceCode(device, user, uri, json.optString("message", ""),
                Math.max(0L, json.optLong("expires_in", 0L)),
                Math.max(1L, json.optLong("interval", 5L)));
        }

        public String getDeviceCode() { return deviceCode; }
        public String getUserCode() { return userCode; }
        public String getVerificationUri() { return verificationUri; }
        public String getMessage() { return message; }
        public long getExpiresInSeconds() { return expiresInSeconds; }
        public long getIntervalSeconds() { return intervalSeconds; }
    }

    public static final class TokenResult {
        private final boolean successful;
        private final String accessToken;
        private final String refreshToken;
        private final String tokenType;
        private final long expiresInSeconds;
        private final String scope;
        private final String error;
        private final String errorDescription;

        private TokenResult(boolean successful, String accessToken, String refreshToken,
                            String tokenType, long expiresInSeconds, String scope,
                            String error, String errorDescription) {
            this.successful = successful;
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.tokenType = tokenType;
            this.expiresInSeconds = expiresInSeconds;
            this.scope = scope;
            this.error = error;
            this.errorDescription = errorDescription;
        }

        static TokenResult fromJson(JSONObject json) {
            String access = json == null ? "" : json.optString("access_token", "");
            if (access.isEmpty()) return error("invalid_token_response", "Microsoft did not return an access token.");
            return success(access, json.optString("refresh_token", ""),
                json.optString("token_type", "Bearer"), json.optLong("expires_in", 0L),
                json.optString("scope", ""));
        }
        static TokenResult success(String access, String refresh, String type, long expiry, String scope) {
            return new TokenResult(true, access, refresh, type, expiry, scope, "", "");
        }
        static TokenResult error(String error, String description) {
            return new TokenResult(false, "", "", "", 0L, "", error, description);
        }
        public boolean isSuccessful() { return successful; }
        public String getAccessToken() { return accessToken; }
        public String getRefreshToken() { return refreshToken; }
        public String getTokenType() { return tokenType; }
        public long getExpiresInSeconds() { return expiresInSeconds; }
        public String getScope() { return scope; }
        public String getError() { return error; }
        public String getErrorDescription() { return errorDescription; }
        public boolean isAuthorizationPending() { return "authorization_pending".equals(error); }
        public boolean isSlowDown() { return "slow_down".equals(error); }
        public boolean isExpired() { return "expired_token".equals(error); }
        public boolean isDeclined() {
            return "authorization_declined".equals(error) || "access_denied".equals(error);
        }
    }
}
