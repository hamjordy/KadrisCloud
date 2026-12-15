package nl.kadris.cloud.device;

/** Maps common Android gamepad and TV-remote key codes to neutral UI actions. */
public final class ControllerInputMapper {
    private ControllerInputMapper() { }

    public static String describe(int keyCode) {
        switch (keyCode) {
            case 19: return "Navigeren omhoog";
            case 20: return "Navigeren omlaag";
            case 21: return "Navigeren naar links";
            case 22: return "Navigeren naar rechts";
            case 23: return "Selecteren / bevestigen";
            case 4: return "Terug";
            case 96: return "Gamepad A • bevestigen";
            case 97: return "Gamepad B • terug / annuleren";
            case 99: return "Gamepad X";
            case 100: return "Gamepad Y";
            case 102: return "Linker schouderknop";
            case 103: return "Rechter schouderknop";
            case 104: return "Linker trigger";
            case 105: return "Rechter trigger";
            case 106: return "Linker stick indrukken";
            case 107: return "Rechter stick indrukken";
            case 108: return "Start / menu";
            case 109: return "Select / opties";
            default: return "Niet toegewezen (" + keyCode + ")";
        }
    }

    public static boolean isRecognized(int keyCode) {
        return !describe(keyCode).startsWith("Niet toegewezen");
    }
}
