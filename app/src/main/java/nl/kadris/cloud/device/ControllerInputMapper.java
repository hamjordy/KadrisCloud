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
            case 110: return "Linker stick omhoog (klik)";
            case 111: return "Linker stick omlaag (klik)";
            case 112: return "Rechter stick omhoog (klik)";
            case 113: return "Rechter stick omlaag (klik)";
            case 114: return "Mediavolume zachter";
            case 115: return "Mediavolume harder";
            case 188: return "Gamepad 1";
            case 189: return "Gamepad 2";
            case 190: return "Gamepad 3";
            case 191: return "Gamepad 4";
            case 192: return "Gamepad 5";
            case 193: return "Gamepad 6";
            case 194: return "Gamepad 7";
            case 195: return "Gamepad 8";
            case 196: return "Gamepad 9";
            case 197: return "Gamepad 10";
            case 198: return "Gamepad 11";
            case 199: return "Gamepad 12";
            case 200: return "Gamepad 13";
            case 201: return "Gamepad 14";
            case 202: return "Gamepad 15";
            case 203: return "Gamepad 16";
            default: return "Niet toegewezen (" + keyCode + ")";
        }
    }

    public static boolean isRecognized(int keyCode) {
        return !describe(keyCode).startsWith("Niet toegewezen");
    }
}
