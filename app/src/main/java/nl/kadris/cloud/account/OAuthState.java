package nl.kadris.cloud.account;

import java.security.SecureRandom;

/** Generates one-time OAuth state values to bind a callback to its sign-in attempt. */
public final class OAuthState {
    private static final char[] ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private OAuthState() { }

    public static String newValue() {
        char[] value = new char[32];
        for (int i = 0; i < value.length; i++) {
            value[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(value);
    }

    public static boolean matches(String expected, String returned) {
        if (expected == null || returned == null) return false;
        if (expected.length() != returned.length()) return false;
        int difference = 0;
        for (int i = 0; i < expected.length(); i++) {
            difference |= expected.charAt(i) ^ returned.charAt(i);
        }
        return difference == 0;
    }
}
