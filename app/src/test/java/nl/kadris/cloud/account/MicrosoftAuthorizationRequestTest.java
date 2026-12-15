package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class MicrosoftAuthorizationRequestTest {
    @Test public void buildsAuthorizationCodePkceRequest() {
        MicrosoftOAuthConfig config = new MicrosoftOAuthConfig(
            "client-id", "kadris://oauth/callback",
            "https://login.microsoftonline.com/consumers/oauth2/v2.0/",
            "openid offline_access");
        String url = MicrosoftAuthorizationRequest.buildUrl(config, "state-value", "challenge-value");
        assertTrue(url.startsWith("https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize?"));
        assertTrue(url.contains("response_type=code"));
        assertTrue(url.contains("code_challenge_method=S256"));
        assertTrue(url.contains("state=state-value"));
        assertTrue(url.contains("redirect_uri=kadris%3A%2F%2Foauth%2Fcallback"));
    }
}
