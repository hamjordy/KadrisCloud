package nl.kadris.cloud.device;

import java.util.Locale;

/** Describes the local Android form factor; it does not imply cloud-streaming compatibility. */
public final class DeviceProfile {
    private final String formFactor;
    private final String manufacturer;
    private final String model;
    private final int sdkInt;

    private DeviceProfile(String formFactor, String manufacturer, String model, int sdkInt) {
        this.formFactor = formFactor;
        this.manufacturer = clean(manufacturer, "Onbekend");
        this.model = clean(model, "Onbekend");
        this.sdkInt = Math.max(0, sdkInt);
    }

    public static DeviceProfile create(boolean televisionMode, boolean leanbackFeature,
            String manufacturer, String model, int sdkInt) {
        String factor = televisionMode || leanbackFeature ? "Android TV" : "Android-apparaat";
        return new DeviceProfile(factor, manufacturer, model, sdkInt);
    }

    public String getFormFactor() { return formFactor; }
    public String getManufacturer() { return manufacturer; }
    public String getModel() { return model; }
    public int getSdkInt() { return sdkInt; }

    public String getSummary() {
        return formFactor + " • " + manufacturer + " " + model + " • Android API " + sdkInt;
    }

    private static String clean(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
