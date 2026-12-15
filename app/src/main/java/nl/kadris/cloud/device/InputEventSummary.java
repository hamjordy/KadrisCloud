package nl.kadris.cloud.device;

/** Human-readable summary of the last Android key event for diagnostics. */
public final class InputEventSummary {
    private InputEventSummary() {}

    public static String describe(String keyName, String deviceName, boolean gamepad) {
        String key = keyName == null || keyName.trim().isEmpty() ? "Onbekende toets" : keyName;
        String device = deviceName == null || deviceName.trim().isEmpty()
            ? "Onbekend invoerapparaat" : deviceName;
        return key + " • " + device + (gamepad ? " • gamepad" : " • afstandsbediening/toetsenbord");
    }
}
