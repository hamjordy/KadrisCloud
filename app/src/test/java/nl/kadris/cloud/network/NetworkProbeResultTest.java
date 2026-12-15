package nl.kadris.cloud.network;

import org.junit.Test;
import static org.junit.Assert.*;

public class NetworkProbeResultTest {
    @Test public void classifiesFastHttpsResponse() {
        NetworkProbeResult result = NetworkProbeResult.success(200, 80);
        assertTrue(result.isReachable());
        assertEquals("Snelle HTTPS-respons", result.getStatusLabel());
    }

    @Test public void classifiesSlowHttpsResponse() {
        assertEquals("Trage HTTPS-respons", NetworkProbeResult.success(200, 650).getStatusLabel());
    }

    @Test public void treatsClientRedirectResponsesAsReachable() {
        assertTrue(NetworkProbeResult.success(302, 210).isReachable());
    }

    @Test public void reportsFailedProbe() {
        NetworkProbeResult result = NetworkProbeResult.failure(3000, "Timeout");
        assertFalse(result.isReachable());
        assertEquals("Xbox-webendpoint niet bereikbaar", result.getStatusLabel());
    }

    @Test public void clampsNegativeElapsedTime() {
        assertEquals(0L, NetworkProbeResult.success(204, -5).getElapsedMillis());
    }
}
