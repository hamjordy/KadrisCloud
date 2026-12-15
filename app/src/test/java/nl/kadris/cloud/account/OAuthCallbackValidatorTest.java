package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class OAuthCallbackValidatorTest {
    private static final String REDIRECT = "kadris://oauth/callback";

    @Test public void acceptsCodeOnlyForMatchingRedirectAndState() {
        assertEquals("abc123", OAuthCallbackValidator.authorizationCode(
            REDIRECT + "?code=abc123&state=state-1", REDIRECT, "state-1"));
    }

    @Test public void rejectsWrongState() {
        assertNull(OAuthCallbackValidator.authorizationCode(
            REDIRECT + "?code=abc123&state=wrong", REDIRECT, "state-1"));
    }

    @Test public void rejectsDifferentRedirect() {
        assertNull(OAuthCallbackValidator.authorizationCode(
            "https://evil.example/callback?code=abc123&state=state-1",
            REDIRECT, "state-1"));
    }

    @Test public void rejectsProviderErrorAndMissingCode() {
        assertNull(OAuthCallbackValidator.authorizationCode(
            REDIRECT + "?error=access_denied&state=state-1", REDIRECT, "state-1"));
        assertNull(OAuthCallbackValidator.authorizationCode(
            REDIRECT + "?state=state-1", REDIRECT, "state-1"));
    }
}
