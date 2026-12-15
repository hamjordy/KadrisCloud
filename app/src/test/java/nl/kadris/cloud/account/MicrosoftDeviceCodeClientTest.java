package nl.kadris.cloud.account;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class MicrosoftDeviceCodeClientTest {
    @Test public void acceptsValidDeviceCodeResponse() throws Exception {
        MicrosoftDeviceCodeClient.DeviceCode code =
            MicrosoftDeviceCodeClient.DeviceCode.fromJson(new JSONObject(
                "{\"device_code\":\"secret-device\",\"user_code\":\"ABCD-EFGH\","
                + "\"verification_uri\":\"https://microsoft.com/devicelogin\","
                + "\"expires_in\":900,\"interval\":5}"));
        assertEquals("ABCD-EFGH", code.getUserCode());
        assertEquals("https://microsoft.com/devicelogin", code.getVerificationUri());
        assertEquals(900L, code.getExpiresInSeconds());
        assertEquals(5L, code.getIntervalSeconds());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonHttpsVerificationUri() throws Exception {
        MicrosoftDeviceCodeClient.DeviceCode.fromJson(new JSONObject(
            "{\"device_code\":\"x\",\"user_code\":\"123\","
            + "\"verification_uri\":\"http://example.com\"}"));
    }

    @Test public void clampsInvalidPollingIntervalToOneSecond() throws Exception {
        MicrosoftDeviceCodeClient.DeviceCode code =
            MicrosoftDeviceCodeClient.DeviceCode.fromJson(new JSONObject(
                "{\"device_code\":\"x\",\"user_code\":\"123\","
                + "\"verification_uri\":\"https://microsoft.com/devicelogin\","
                + "\"interval\":0}"));
        assertEquals(1L, code.getIntervalSeconds());
    }

    @Test public void identifiesExpectedPollingStates() {
        MicrosoftDeviceCodeClient.TokenResult pending =
            MicrosoftDeviceCodeClient.TokenResult.error("authorization_pending", "wait");
        assertTrue(pending.isAuthorizationPending());
        assertFalse(pending.isSuccessful());

        MicrosoftDeviceCodeClient.TokenResult slow =
            MicrosoftDeviceCodeClient.TokenResult.error("slow_down", "wait longer");
        assertTrue(slow.isSlowDown());

        MicrosoftDeviceCodeClient.TokenResult expired =
            MicrosoftDeviceCodeClient.TokenResult.error("expired_token", "expired");
        assertTrue(expired.isExpired());

        MicrosoftDeviceCodeClient.TokenResult declined =
            MicrosoftDeviceCodeClient.TokenResult.error("authorization_declined", "declined");
        assertTrue(declined.isDeclined());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsBlankClientId() {
        new MicrosoftDeviceCodeClient(" ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInsecureAuthority() {
        new MicrosoftDeviceCodeClient("client-id", "http://login.example/", "openid");
    }
    @Test public void parsesRefreshedTokenAndRotatedRefreshToken() throws Exception {
        MicrosoftDeviceCodeClient.TokenResult refreshed =
            MicrosoftDeviceCodeClient.TokenResult.fromJson(new JSONObject(
                "{\\"access_token\\":\\"new-access\\",\\"refresh_token\\":\\"new-refresh\\","
                + "\\"token_type\\":\\"Bearer\\",\\"expires_in\\":3600,"
                + "\\"scope\\":\\"openid xboxlive.signin\\"}"));
        assertTrue(refreshed.isSuccessful());
        assertEquals("new-access", refreshed.getAccessToken());
        assertEquals("new-refresh", refreshed.getRefreshToken());
        assertEquals(3600L, refreshed.getExpiresInSeconds());
        assertEquals("openid xboxlive.signin", refreshed.getScope());
    }

    @Test public void rejectsTokenResponseWithoutAccessToken() throws Exception {
        MicrosoftDeviceCodeClient.TokenResult invalid =
            MicrosoftDeviceCodeClient.TokenResult.fromJson(new JSONObject(
                "{\\"refresh_token\\":\\"refresh-only\\"}"));
        assertFalse(invalid.isSuccessful());
        assertEquals("invalid_token_response", invalid.getError());
    }

}
