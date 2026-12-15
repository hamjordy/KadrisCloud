package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class PkceTest {
    @Test public void verifierHasRfc7636LengthAndUrlSafeCharacters() {
        String verifier = Pkce.newVerifier();
        assertEquals(43, verifier.length());
        assertTrue(verifier.matches("[A-Za-z0-9_-]+"));
    }

    @Test public void generatedVerifiersAreDifferent() {
        assertNotEquals(Pkce.newVerifier(), Pkce.newVerifier());
    }

    @Test public void challengeUsesSha256AndUrlSafeEncoding() {
        String challenge = Pkce.challengeFor("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ012");
        assertEquals(43, challenge.length());
        assertTrue(challenge.matches("[A-Za-z0-9_-]+"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsShortVerifier() {
        Pkce.challengeFor("too-short");
    }
}
