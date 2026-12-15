package nl.kadris.cloud.account;

import org.junit.Test;
import static org.junit.Assert.*;

public class OAuthTokenMetadataTest {
    @Test public void computesExpiryFromReceiptTime() {
        OAuthTokenMetadata metadata = new OAuthTokenMetadata("Bearer", "openid profile", 1000L, 3600L);
        assertEquals(3601000L, metadata.getExpiresAtEpochMillis());
        assertFalse(metadata.isExpired(2000L));
        assertTrue(metadata.isExpired(3601000L));
    }

    @Test public void detectsTokensNearExpiry() {
        OAuthTokenMetadata metadata = new OAuthTokenMetadata("Bearer", "", 1000L, 60L);
        assertFalse(metadata.expiresSoon(10000L, 10000L));
        assertTrue(metadata.expiresSoon(51000L, 10000L));
    }

    @Test public void defaultsMissingTokenType() {
        OAuthTokenMetadata metadata = new OAuthTokenMetadata("", null, 1000L, 10L);
        assertEquals("Bearer", metadata.getTokenType());
        assertEquals("", metadata.getScope());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonPositiveExpiry() {
        new OAuthTokenMetadata("Bearer", "", 1000L, 0L);
    }
}
