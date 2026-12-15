package nl.kadris.cloud.device;

/** Runtime input summary; detection does not guarantee every game's controller mapping. */
public final class ControllerProfile {
    private final int connectedGamepads;
    private final int connectedDpads;
    private final boolean platformAdvertisesGamepad;

    private ControllerProfile(int connectedGamepads, int connectedDpads,
            boolean platformAdvertisesGamepad) {
        this.connectedGamepads = Math.max(0, connectedGamepads);
        this.connectedDpads = Math.max(0, connectedDpads);
        this.platformAdvertisesGamepad = platformAdvertisesGamepad;
    }

    public static ControllerProfile create(int connectedGamepads, int connectedDpads,
            boolean platformAdvertisesGamepad) {
        return new ControllerProfile(connectedGamepads, connectedDpads, platformAdvertisesGamepad);
    }

    public int getConnectedGamepads() { return connectedGamepads; }
    public int getConnectedDpads() { return connectedDpads; }
    public boolean isPlatformAdvertisedGamepad() { return platformAdvertisesGamepad; }
    public boolean hasConnectedGamepad() { return connectedGamepads > 0; }

    public String getSummary() {
        return connectedGamepads + " gamepad(s) • " + connectedDpads + " D-pad-apparaat/apparaten";
    }

    public String getStatus() {
        if (hasConnectedGamepad()) return "Controller gedetecteerd";
        if (connectedDpads > 0) return "Afstandsbediening of D-pad gedetecteerd";
        if (platformAdvertisesGamepad) return "Gamepad-ondersteuning aanwezig; geen controller aangesloten";
        return "Geen controller gedetecteerd";
    }
}
