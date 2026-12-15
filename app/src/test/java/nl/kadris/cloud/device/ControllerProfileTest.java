package nl.kadris.cloud.device;

import org.junit.Test;
import static org.junit.Assert.*;

public class ControllerProfileTest {
    @Test public void reportsConnectedGamepad() {
        ControllerProfile profile = ControllerProfile.create(1, 0, true);
        assertTrue(profile.hasConnectedGamepad());
        assertEquals("Controller gedetecteerd", profile.getStatus());
    }

    @Test public void distinguishesRemoteDpadFromGamepad() {
        ControllerProfile profile = ControllerProfile.create(0, 1, false);
        assertFalse(profile.hasConnectedGamepad());
        assertEquals("Afstandsbediening of D-pad gedetecteerd", profile.getStatus());
    }

    @Test public void doesNotClaimControllerIsConnectedFromFeatureFlag() {
        ControllerProfile profile = ControllerProfile.create(0, 0, true);
        assertFalse(profile.hasConnectedGamepad());
        assertEquals("Gamepad-ondersteuning aanwezig; geen controller aangesloten", profile.getStatus());
    }

    @Test public void clampsNegativeDeviceCounts() {
        ControllerProfile profile = ControllerProfile.create(-1, -3, false);
        assertEquals(0, profile.getConnectedGamepads());
        assertEquals(0, profile.getConnectedDpads());
    }
}
