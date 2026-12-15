package nl.kadris.cloud.catalog;

import java.util.Collections;
import java.util.List;

/** Converts provider outcomes into explicit, UI-safe catalog states. */
public final class CatalogRepository {
    private CatalogRepository() {}

    public static CatalogSnapshot load(CatalogProvider provider, long fetchedAtEpochMillis) {
        if (provider == null) {
            return new CatalogSnapshot(CatalogSnapshot.State.SOURCE_UNAVAILABLE,
                "No approved provider configured", fetchedAtEpochMillis, Collections.emptyList());
        }
        String sourceName = provider.getSourceName();
        if (sourceName == null || sourceName.trim().isEmpty()) sourceName = "Unidentified provider";
        try {
            List<Game> games = provider.loadGames();
            if (games == null || games.isEmpty()) {
                return new CatalogSnapshot(CatalogSnapshot.State.EMPTY, sourceName,
                    fetchedAtEpochMillis, Collections.emptyList());
            }
            return new CatalogSnapshot(CatalogSnapshot.State.READY, sourceName,
                fetchedAtEpochMillis, games);
        } catch (Exception exception) {
            return new CatalogSnapshot(CatalogSnapshot.State.SOURCE_UNAVAILABLE, sourceName,
                fetchedAtEpochMillis, Collections.emptyList());
        }
    }
}
