package nl.kadris.cloud.account;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Validates callback origin/path and state before exposing an authorization code. */
public final class OAuthCallbackValidator {
    private OAuthCallbackValidator() { }

    public static String authorizationCode(String callbackUrl, String expectedRedirect,
                                           String expectedState) {
        if (callbackUrl == null || expectedRedirect == null || expectedState == null) return null;
        try {
            URI callback = URI.create(callbackUrl);
            URI redirect = URI.create(expectedRedirect);
            if (!same(callback.getScheme(), redirect.getScheme())
                || !same(callback.getAuthority(), redirect.getAuthority())
                || !same(normalizePath(callback.getPath()), normalizePath(redirect.getPath()))) {
                return null;
            }
            Map<String, String> parameters = parseQuery(callback.getRawQuery());
            if (!OAuthState.matches(expectedState, parameters.get("state"))) return null;
            if (parameters.containsKey("error")) return null;
            String code = parameters.get("code");
            return code == null || code.trim().isEmpty() ? null : code;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) return result;
        for (String part : query.split("&")) {
            int separator = part.indexOf('=');
            String key = separator < 0 ? part : part.substring(0, separator);
            String value = separator < 0 ? "" : part.substring(separator + 1);
            key = URLDecoder.decode(key, StandardCharsets.UTF_8);
            value = URLDecoder.decode(value, StandardCharsets.UTF_8);
            if (result.containsKey(key)) return new HashMap<>();
            result.put(key, value);
        }
        return result;
    }

    private static String normalizePath(String path) {
        if (path == null || path.isEmpty()) return "/";
        return path;
    }

    private static boolean same(String left, String right) {
        return left == null ? right == null : left.equalsIgnoreCase(right);
    }
}
