package nl.kadris.cloud.device;

import org.junit.Test;
import static org.junit.Assert.*;

public class DeviceProfileTest {
    @Test public void detectsTelevisionFromEitherAndroidSignal() {
        assertEquals("Android TV", DeviceProfile.create(true, false, "TCL", "TV", 35).getFormFactor());
        assertEquals("Android TV", DeviceProfile.create(false, true, "Google", "Chromecast", 34).getFormFactor());
    }

    @Test public void doesNotAssumePhoneMeansStreamingCompatible() {
        DeviceProfile profile = DeviceProfile.create(false, false, "Google", "Pixel", 35);
        assertEquals("Android-apparaat", profile.getFormFactor());
        assertEquals("Android-apparaat • Google Pixel • Android API 35", profile.getSummary());
    }

    @Test public void handlesMissingDeviceMetadata() {
        DeviceProfile profile = DeviceProfile.create(false, false, null, " ", 0);
        assertEquals("Onbekend Onbekend", profile.getManufacturer() + " " + profile.getModel());
        assertEquals(0, profile.getSdkInt());
    }
}
