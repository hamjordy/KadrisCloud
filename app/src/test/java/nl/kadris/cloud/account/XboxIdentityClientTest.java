package nl.kadris.cloud.account;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class XboxIdentityClientTest {
    @Test public void parsesXboxUserTokenAndHash() throws Exception {
        XboxIdentityClient.XboxUserToken result = XboxIdentityClient.parseUserToken(
            new JSONObject("{\\"Token\\":\\"user-token\\",\\"DisplayClaims\\":{\\"xui\\":[{\\"uhs\\":\\"hash123\\"}]}}"));
        assertEquals("user-token", result.token);
        assertEquals("hash123", result.userHash);
    }

    @Test public void parsesXstsIdentityClaims() throws Exception {
        XboxIdentityClient.IdentityResult result = XboxIdentityClient.parseIdentityResult("user-token",
            new JSONObject("{\\"Token\\":\\"xsts-token\\",\\"DisplayClaims\\":{\\"xui\\":[{"
                + "\\"uhs\\":\\"hash123\\",\\"gtg\\":\\"PlayerOne\\",\\"xid\\":\\"12345\\"}]}}"));
        assertEquals("xsts-token", result.getXstsToken());
        assertEquals("hash123", result.getUserHash());
        assertEquals("PlayerOne", result.getGamertag());
        assertEquals("12345", result.getXuid());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUserResponseWithoutHash() throws Exception {
        XboxIdentityClient.parseUserToken(new JSONObject("{\\"Token\\":\\"user-token\\"}"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsXstsResponseWithoutToken() throws Exception {
        XboxIdentityClient.parseIdentityResult("user-token", new JSONObject("{}"));
    }
}
