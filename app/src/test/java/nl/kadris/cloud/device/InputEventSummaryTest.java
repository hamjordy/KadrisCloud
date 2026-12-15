package nl.kadris.cloud.device;

import org.junit.Test;
import static org.junit.Assert.*;

public class InputEventSummaryTest {
    @Test public void includesKeyAndControllerName() {
        assertEquals("DPAD_UP • Xbox Wireless Controller • gamepad",
            InputEventSummary.describe("DPAD_UP", "Xbox Wireless Controller", true));
    }

    @Test public void labelsRemoteInput() {
        assertEquals("ENTER • Android TV Remote • afstandsbediening/toetsenbord",
            InputEventSummary.describe("ENTER", "Android TV Remote", false));
    }

    @Test public void handlesMissingDeviceInformation() {
        assertEquals("Onbekende toets • Onbekend invoerapparaat • afstandsbediening/toetsenbord",
            InputEventSummary.describe(null, null, false));
    }
}
