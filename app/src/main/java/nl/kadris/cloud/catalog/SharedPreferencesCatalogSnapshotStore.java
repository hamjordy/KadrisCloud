package nl.kadris.cloud.catalog;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Persists catalog snapshots locally so the TV app can show cached data offline. */
public final class SharedPreferencesCatalogSnapshotStore implements CatalogSnapshotStore {
    private static final String KEY = "catalog_snapshot_v1";
    private final SharedPreferences preferences;

    public SharedPreferencesCatalogSnapshotStore(SharedPreferences preferences) {
        if (preferences == null) throw new IllegalArgumentException("preferences must not be null");
        this.preferences = preferences;
    }

    @Override public CatalogSnapshot read() {
        String encoded = preferences.getString(KEY, null);
        if (encoded == null || encoded.trim().isEmpty()) return null;
        try {
            JSONObject root = new JSONObject(encoded);
            CatalogSnapshot.State state = CatalogSnapshot.State.valueOf(root.getString("state"));
            String source = root.getString("source");
            long fetchedAt = root.getLong("fetchedAt");
            JSONArray entries = root.getJSONArray("games");
            List<Game> games = new ArrayList<>();
            for (int i = 0; i < entries.length(); i++) {
                JSONObject item = entries.getJSONObject(i);
                JSONArray platformValues = item.optJSONArray("platforms");
                List<String> platforms = new ArrayList<>();
                if (platformValues != null) {
                    for (int p = 0; p < platformValues.length(); p++) {
                        String value = platformValues.optString(p, "");
                        if (!value.trim().isEmpty()) platforms.add(value);
                    }
                }
                games.add(new Game(item.getString("id"), item.getString("title"),
                    item.optString("genre", ""), platforms,
                    CloudAvailability.valueOf(item.getString("availability"))));
            }
            return new CatalogSnapshot(state, source, fetchedAt, games);
        } catch (JSONException | IllegalArgumentException malformed) {
            // Corrupt or outdated cache is ignored rather than shown as trustworthy data.
            return null;
        }
    }

    @Override public void write(CatalogSnapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        try {
            JSONObject root = new JSONObject();
            root.put("state", snapshot.getState().name());
            root.put("source", snapshot.getSourceName());
            root.put("fetchedAt", snapshot.getFetchedAtEpochMillis());
            JSONArray entries = new JSONArray();
            for (Game game : snapshot.getGames()) {
                JSONObject item = new JSONObject();
                item.put("id", game.getId());
                item.put("title", game.getTitle());
                item.put("genre", game.getGenre());
                item.put("availability", game.getAvailability().name());
                JSONArray platforms = new JSONArray();
                for (String platform : game.getPlatforms()) platforms.put(platform);
                item.put("platforms", platforms);
                entries.put(item);
            }
            root.put("games", entries);
            preferences.edit().putString(KEY, root.toString()).apply();
        } catch (JSONException impossibleForValidModel) {
            throw new IllegalStateException("Could not serialize catalog snapshot",
                impossibleForValidModel);
        }
    }
}
