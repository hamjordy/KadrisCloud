package nl.kadris.cloud.device;

import org.junit.Test;
import static org.junit.Assert.*;

public class AnalogInputSummaryTest {
    @Test public void reportsStickDirectionsAndTriggerValues() {
        String summary = AnalogInputSummary.describe("Xbox Controller",
            -0.8f, -0.9f, 0.7f, 0.8f, 0.5f, 1.0f);
        assertTrue(summary.contains("Xbox Controller"));
        assertTrue(summary.contains("Links: links / omhoog"));
        assertTrue(summary.contains("Rechts: rechts / omlaag"));
        assertTrue(summary.contains("L2: 50%"));
        assertTrue(summary.contains("R2: 100%"));
    }

    @Test public void appliesDeadZoneToStickMovement() {
        String summary = AnalogInputSummary.describe(null,
            0.1f, -0.1f, 0f, 0.14f, 0f, 0f);
        assertTrue(summary.contains("Onbekende controller"));
        assertTrue(summary.contains("Links: midden / midden"));
        assertTrue(summary.contains("Rechts: midden / midden"));
    }

    @Test public void marksUnsupportedAxesAsNotPresent() {
        String summary = AnalogInputSummary.describe("Basic Pad",
            0f, 0f, 0f, 0f, 0f, 0f, true, false, false, true);
        assertTrue(summary.contains("Links: midden / midden"));
        assertTrue(summary.contains("Rechts: niet aanwezig"));
        assertTrue(summary.contains("L2: niet aanwezig"));
        assertTrue(summary.contains("R2: 0%"));
    }

    @Test public void usesControllerFlatAndReportsHatDpad() {
        String summary = AnalogInputSummary.describe("TV Pad",
            0.12f, -0.12f, 0.7f, 0f, 0f, 0f,
            true, true, false, false, 0.15f, 0.05f, -1f, 1f, true);
        assertTrue(summary.contains("Links: midden / midden"));
        assertTrue(summary.contains("Rechts: rechts / midden"));
        assertTrue(summary.contains("D-pad: links / omlaag"));
        assertTrue(summary.contains("L2: niet aanwezig"));
    }

    @Test public void clampsTriggerValues() {
        String summary = AnalogInputSummary.describe("Pad",
            0f, 0f, 0f, 0f, -0.5f, 1.5f);
        assertTrue(summary.contains("L2: 0%"));
        assertTrue(summary.contains("R2: 100%"));
    }
}
