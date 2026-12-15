package nl.kadris.cloud.account;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Experimental Xbox identity exchange based on Microsoft's documented Xbox services
 * user-authentication and XSTS request formats. An XSTS token is NOT an xCloud GS token.
 */
public final class XboxIdentityClient {
    private static final String USER_AUTH = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS_AUTH = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final int TIMEOUT_MS = 15000;

    public IdentityResult authenticate(String microsoftAccessToken) throws Exception {
        if (microsoftAccessToken == null || microsoftAccessToken.trim().isEmpty()) {
            throw new IllegalArgumentException("Microsoft access token is required");
        }
        JSONObject userRequest = new JSONObject();
        userRequest.put("RelyingParty", "http://auth.xboxlive.com");
        userRequest.put("TokenType", "JWT");
        JSONObject userProperties = new JSONObject();
        userProperties.put("AuthMethod", "RPS");
        userProperties.put("SiteName", "user.auth.xboxlive.com");
        userProperties.put("RpsTicket", "d=" + microsoftAccessToken);
        userRequest.put("Properties", userProperties);
        JSONObject userResponse = post(USER_AUTH, userRequest);
        XboxUserToken userToken = parseUserToken(userResponse);

        JSONObject xstsResponse = requestXsts(userToken.token, "http://xboxlive.com");
        return parseIdentityResult(userToken.token, xstsResponse);
    }

    /**
     * Experimental xCloud-only relying party found in independent protocol research.
     * This is not a Microsoft-documented public third-party API and may be rejected or change.
     */
    public String requestExperimentalCloudXsts(String xboxUserToken) throws Exception {
        if (xboxUserToken == null || xboxUserToken.trim().isEmpty()) {
            throw new IllegalArgumentException("Xbox user token is required");
        }
        JSONObject response = requestXsts(xboxUserToken, "http://gssv.xboxlive.com/");
        String token = response.optString("Token", "");
        if (token.isEmpty()) throw new IllegalArgumentException("Xbox did not return a GSSV XSTS token");
        return token;
    }

    private static JSONObject requestXsts(String xboxUserToken, String relyingParty) throws Exception {
        JSONObject request = new JSONObject();
        request.put("RelyingParty", relyingParty);
        request.put("TokenType", "JWT");
        JSONObject properties = new JSONObject();
        properties.put("SandboxId", "RETAIL");
        JSONArray tokens = new JSONArray();
        tokens.put(xboxUserToken);
        properties.put("UserTokens", tokens);
        request.put("Properties", properties);
        return post(XSTS_AUTH, request);
    }

    private static JSONObject post(String endpoint, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setDoOutput(true);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        connection.setRequestProperty("x-xbl-contract-version", "1");
        try {
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
            int status = connection.getResponseCode();
            InputStream input = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
            if (input == null) throw new IllegalStateException("Xbox services returned HTTP " + status);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int count;
            try (InputStream stream = input) {
                while ((count = stream.read(chunk)) != -1) buffer.write(chunk, 0, count);
            }
            String response = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            JSONObject json = new JSONObject(response);
            if (status < 200 || status >= 300) {
                String xboxCode = json.optString("XErr", json.optString("error", "http_" + status));
                throw new XboxIdentityException(status, xboxCode,
                    "Xbox identity exchange rejected the request (HTTP " + status + ", code " + xboxCode + ").");
            }
            return json;
        } finally {
            connection.disconnect();
        }
    }

    static XboxUserToken parseUserToken(JSONObject json) {
        if (json == null) throw new IllegalArgumentException("Xbox user response is required");
        String token = json.optString("Token", "");
        JSONObject claims = json.optJSONObject("DisplayClaims");
        JSONArray users = claims == null ? null : claims.optJSONArray("xui");
        JSONObject user = users == null || users.length() == 0 ? null : users.optJSONObject(0);
        String userHash = user == null ? "" : user.optString("uhs", "");
        if (token.isEmpty() || userHash.isEmpty()) {
            throw new IllegalArgumentException("Xbox user response is missing token or user hash");
        }
        return new XboxUserToken(token, userHash);
    }

    static IdentityResult parseIdentityResult(String userToken, JSONObject json) {
        if (userToken == null || userToken.isEmpty() || json == null) {
            throw new IllegalArgumentException("Xbox identity response is incomplete");
        }
        String xstsToken = json.optString("Token", "");
        JSONObject claims = json.optJSONObject("DisplayClaims");
        JSONArray users = claims == null ? null : claims.optJSONArray("xui");
        JSONObject user = users == null || users.length() == 0 ? null : users.optJSONObject(0);
        String userHash = user == null ? "" : user.optString("uhs", "");
        String gamertag = user == null ? "" : user.optString("gtg", "");
        String xuid = user == null ? "" : user.optString("xid", "");
        if (xstsToken.isEmpty() || userHash.isEmpty()) {
            throw new IllegalArgumentException("Xbox XSTS response is missing token or user identity");
        }
        return new IdentityResult(userToken, xstsToken, userHash, gamertag, xuid);
    }

    static final class XboxUserToken {
        final String token;
        final String userHash;
        XboxUserToken(String token, String userHash) { this.token = token; this.userHash = userHash; }
    }

    public static final class IdentityResult {
        private final String userToken, xstsToken, userHash, gamertag, xuid;
        IdentityResult(String userToken, String xstsToken, String userHash, String gamertag, String xuid) {
            this.userToken = userToken; this.xstsToken = xstsToken; this.userHash = userHash;
            this.gamertag = gamertag; this.xuid = xuid;
        }
        public String getUserToken() { return userToken; }
        public String getXstsToken() { return xstsToken; }
        public String getUserHash() { return userHash; }
        public String getGamertag() { return gamertag; }
        public String getXuid() { return xuid; }
    }

    public static final class XboxIdentityException extends Exception {
        private final int httpStatus;
        private final String xboxErrorCode;
        XboxIdentityException(int status, String code, String message) {
            super(message); httpStatus = status; xboxErrorCode = code;
        }
        public int getHttpStatus() { return httpStatus; }
        public String getXboxErrorCode() { return xboxErrorCode; }
    }
}
