package nl.kadris.cloud.account;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** RFC 7636 PKCE helpers for a native public OAuth client. */
public final class Pkce {
    private static final char[] BASE64_URL =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private Pkce() { }

    public static String newVerifier() {
        byte[] entropy = new byte[32];
        RANDOM.nextBytes(entropy);
        return base64Url(entropy);
    }

    public static String challengeFor(String verifier) {
        if (verifier == null || verifier.length() < 43 || verifier.length() > 128) {
            throw new IllegalArgumentException("PKCE verifier must contain 43 to 128 characters");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return base64Url(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String base64Url(byte[] input) {
        StringBuilder output = new StringBuilder((input.length * 4 + 2) / 3);
        int index = 0;
        while (index < input.length) {
            int a = input[index++] & 0xff;
            int b = index < input.length ? input[index++] & 0xff : -1;
            int c = index < input.length ? input[index++] & 0xff : -1;
            output.append(BASE64_URL[a >>> 2]);
            output.append(BASE64_URL[((a & 0x03) << 4) | (b < 0 ? 0 : b >>> 4)]);
            if (b >= 0) output.append(BASE64_URL[((b & 0x0f) << 2) | (c < 0 ? 0 : c >>> 6)]);
            if (c >= 0) output.append(BASE64_URL[c & 0x3f]);
        }
        return output.toString();
    }
}
