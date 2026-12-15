package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class MicrosoftOAuthConfigTest {
    @Test public void acceptsRegisteredPublicClientConfiguration() {
        MicrosoftOAuthConfig config = new MicrosoftOAuthConfig(
            "registered-client-id", "nl.kadris.cloud://oauth/callback",
            "https://login.microsoftonline.com/consumers/oauth2/v2.0/",
            "openid offline_access");
        assertEquals("registered-client-id", config.getClientId());
        assertEquals("nl.kadris.cloud://oauth/callback", config.getRedirectUri());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsBlankClientId() {
        new MicrosoftOAuthConfig(" ", "app://callback",
            "https://login.microsoftonline.com/consumers/oauth2/v2.0/", "openid");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonHttpsAuthority() {
        new MicrosoftOAuthConfig("client", "app://callback",
            "http://login.microsoftonline.com/", "openid");
    }
}
