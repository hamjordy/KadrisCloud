package nl.kadris.cloud;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProjectConfigurationTest {
    @Test public void applicationIdentityIsStable() {
        assertEquals("nl.kadris.cloud", BuildConfig.APPLICATION_ID);
    }

    @Test public void initialVersionIsPreview() {
        assertEquals("0.1.0", BuildConfig.VERSION_NAME);
    }
}
