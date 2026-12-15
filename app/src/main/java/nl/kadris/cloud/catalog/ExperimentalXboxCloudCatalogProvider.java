package nl.kadris.cloud.catalog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Experimental adapter for the publicly reachable Xbox Cloud Gaming SIGL catalog.
 *
 * This feed is undocumented by Microsoft and may change or stop working. It is
 * intentionally isolated behind CatalogProvider and must not be described as
 * an officially supported integration. SIGL membership is catalog evidence,
 * not proof of an individual account's subscription or entitlement.
 */
public final class ExperimentalXboxCloudCatalogProvider implements CatalogProvider {
    private static final String CLOUD_ALL_SIGL = "29a81209-df6f-41fd-a528-2ae6b91f719c";
    private static final String SIGL_URL =
        "https://catalog.gamepass.com/sigls/v2?id=" + CLOUD_ALL_SIGL;
    private static final String HYDRATION_URL =
        "https://catalog.gamepass.com/v3/products?hydration=RemoteHighSapphire0";
    private static final int CONNECT_TIMEOUT_MS = 12000;
    private static final int READ_TIMEOUT_MS = 20000;
    private static final int BATCH_SIZE = 50;
    private final String market;
    private final String language;

    public ExperimentalXboxCloudCatalogProvider(String market, String language) {
        this.market = requireValue(market, "market");
        this.language = requireValue(language, "language");
    }

    @Override public String getSourceName() {
        return "Experimentele Xbox Cloud SIGL-feed (" + market + ")";
    }

    @Override public List<Game> loadGames() throws Exception {
        JSONArray entries = new JSONArray(get(
            SIGL_URL + "&market=" + encode(market) + "&language=" + encode(language)));
        List<String> productIds = parseProductIds(entries);
        if (productIds.isEmpty()) {
            throw new IllegalStateException("Xbox cloud catalog returned no product IDs");
        }

        List<Game> games = new ArrayList<>();
        for (int start = 0; start < productIds.size(); start += BATCH_SIZE) {
            JSONArray batch = new JSONArray();
            int end = Math.min(start + BATCH_SIZE, productIds.size());
            for (int i = start; i < end; i++) batch.put(productIds.get(i));
            JSONObject body = new JSONObject();
            body.put("Products", batch);
            String url = HYDRATION_URL + "&market=" + encode(market)
                + "&language=" + encode(language);
            String hydrated = post(url, body.toString());
            games.addAll(parseHydratedGames(hydrated, batch));
        }
        if (games.isEmpty()) {
            throw new IllegalStateException("Xbox cloud catalog IDs could not be hydrated");
        }
        return Collections.unmodifiableList(games);
    }

    static List<String> parseProductIds(JSONArray entries) {
        List<String> productIds = new ArrayList<>();
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        if (entries == null) return Collections.emptyList();
        for (int i = 0; i < entries.length(); i++) {
            JSONObject item = entries.optJSONObject(i);
            if (item == null) continue;
            // SIGL responses may begin with a descriptor object (for example
            // type=Sigl); it is metadata, not a product entry.
            if ("Sigl".equalsIgnoreCase(item.optString("type", "").trim())) continue;
            String id = item.optString("id", "").trim();
            if (!id.isEmpty() && seen.add(id)) productIds.add(id);
        }
        return Collections.unmodifiableList(productIds);
    }

    static List<Game> parseHydratedGames(String response, JSONArray requestedIds) throws Exception {
        if (response == null || requestedIds == null) return Collections.emptyList();
        JSONObject hydrated = new JSONObject(response);
        List<Game> games = new ArrayList<>();
        for (int i = 0; i < requestedIds.length(); i++) {
            String productId = requestedIds.optString(i, "").trim();
            if (productId.isEmpty()) continue;
            JSONObject product = hydrated.optJSONObject(productId);
            if (product == null) continue;
            String title = firstNonBlank(product.optString("ProductTitle", ""),
                product.optString("title", ""));
            if (title.isEmpty()) continue;
            String genre = product.optString("ProductGenre", "");
            games.add(new Game(productId, title, genre,
                Collections.singletonList("Xbox Cloud Gaming"), CloudAvailability.AVAILABLE));
        }
        return Collections.unmodifiableList(games);
    }

    private static String get(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        try {
            return readResponse(connection);
        } finally {
            connection.disconnect();
        }
    }

    private static String post(String address, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        connection.setRequestProperty("ms-cv", "0");
        connection.setRequestProperty("calling-app-name", "Xbox Cloud Gaming Web");
        connection.setRequestProperty("calling-app-version", "21.0.0");
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (java.io.OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
                output.flush();
            }
            return readResponse(connection);
        } finally {
            connection.disconnect();
        }
    }

    private static String readResponse(HttpURLConnection connection) throws Exception {
        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
            ? connection.getInputStream() : connection.getErrorStream();
        if (stream == null) throw new IllegalStateException("Catalog HTTP " + status);
        try (InputStream input = stream; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            String response = new String(output.toByteArray(), StandardCharsets.UTF_8);
            if (status < 200 || status >= 300) {
                throw new IllegalStateException("Catalog HTTP " + status);
            }
            return response;
        }
    }

    private static String encode(String value) throws Exception {
        return URLEncoder.encode(value, "UTF-8");
    }

    private static String requireValue(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.trim().isEmpty()) return first.trim();
        return second == null ? "" : second.trim();
    }
}
