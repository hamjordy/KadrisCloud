package nl.kadris.cloud.device;

import org.junit.Test;
import static org.junit.Assert.*;

public class ControllerInputMapperTest {
    @Test public void mapsDirectionalAndConfirmKeys() {
        assertEquals("Navigeren omhoog", ControllerInputMapper.describe(19));
        assertEquals("Navigeren naar rechts", ControllerInputMapper.describe(22));
        assertEquals("Selecteren / bevestigen", ControllerInputMapper.describe(23));
    }

    @Test public void mapsCommonGamepadFaceButtons() {
        assertEquals("Gamepad A • bevestigen", ControllerInputMapper.describe(96));
        assertEquals("Gamepad B • terug / annuleren", ControllerInputMapper.describe(97));
        assertEquals("Gamepad X", ControllerInputMapper.describe(99));
        assertEquals("Gamepad Y", ControllerInputMapper.describe(100));
    }

    @Test public void mapsShouldersTriggersAndMenuKeys() {
        assertEquals("Linker schouderknop", ControllerInputMapper.describe(102));
        assertEquals("Rechter trigger", ControllerInputMapper.describe(105));
        assertEquals("Start / menu", ControllerInputMapper.describe(108));
        assertEquals("Select / opties", ControllerInputMapper.describe(109));
    }

    @Test public void mapsExtendedGamepadButtons() {
        assertEquals("Gamepad 1", ControllerInputMapper.describe(188));
        assertEquals("Gamepad 16", ControllerInputMapper.describe(203));
    }

    @Test public void unknownKeysRemainExplicitlyUnmapped() {
        assertFalse(ControllerInputMapper.isRecognized(999));
        assertTrue(ControllerInputMapper.describe(999).contains("Niet toegewezen"));
    }
}
