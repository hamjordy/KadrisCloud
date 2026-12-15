package nl.kadris.cloud.device;

import java.util.Locale;

/** Formats normalized Android joystick axes for diagnostics; it does not remap game input. */
public final class AnalogInputSummary {
    private static final float DEAD_ZONE = 0.15f;

    private AnalogInputSummary() { }

    public static String describe(String deviceName, float leftX, float leftY,
            float rightX, float rightY, float leftTrigger, float rightTrigger) {
        String device = deviceName == null || deviceName.trim().isEmpty()
            ? "Onbekende controller" : deviceName.trim();
        return String.format(Locale.ROOT,
            "%s • Links: %s / %s • Rechts: %s / %s • L2: %s • R2: %s",
            device, direction(leftX, true), direction(leftY, false),
            direction(rightX, true), direction(rightY, false),
            percent(leftTrigger), percent(rightTrigger));
    }

    private static String direction(float value, boolean horizontal) {
        if (Float.isNaN(value) || Math.abs(value) < DEAD_ZONE) return "midden";
        if (horizontal) return value < 0 ? "links" : "rechts";
        return value < 0 ? "omhoog" : "omlaag";
    }

    private static String percent(float value) {
        if (Float.isNaN(value)) return "—";
        int normalized = Math.round(Math.max(0f, Math.min(1f, value)) * 100f);
        return normalized + "%";
    }
}
