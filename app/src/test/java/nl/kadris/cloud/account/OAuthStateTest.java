package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class OAuthStateTest {
    @Test public void stateIsRandomAndUrlSafe() {
        String first = OAuthState.newValue();
        assertEquals(32, first.length());
        assertTrue(first.matches("[A-Za-z0-9._~-]+"));
        assertNotEquals(first, OAuthState.newValue());
    }

    @Test public void matchingRejectsDifferentValuesAndNull() {
        assertTrue(OAuthState.matches("same", "same"));
        assertFalse(OAuthState.matches("same", "diff"));
        assertFalse(OAuthState.matches(null, "same"));
    }
}
