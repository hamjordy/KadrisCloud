package nl.kadris.cloud.account;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Builds an authorization-code request for a registered native public client. */
public final class MicrosoftAuthorizationRequest {
    private MicrosoftAuthorizationRequest() { }

    public static String buildUrl(MicrosoftOAuthConfig config, String state,
                                  String codeChallenge) {
        if (config == null) throw new IllegalArgumentException("config is required");
        require(state, "state");
        require(codeChallenge, "codeChallenge");
        return config.getAuthority() + "authorize"
            + "?client_id=" + encode(config.getClientId())
            + "&response_type=code"
            + "&redirect_uri=" + encode(config.getRedirectUri())
            + "&response_mode=query"
            + "&scope=" + encode(config.getScope())
            + "&state=" + encode(state)
            + "&code_challenge=" + encode(codeChallenge)
            + "&code_challenge_method=S256";
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void require(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
