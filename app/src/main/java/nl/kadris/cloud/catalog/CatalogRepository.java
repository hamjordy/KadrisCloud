package nl.kadris.cloud.catalog;

import java.util.Collections;
import java.util.List;

/** Converts provider outcomes into explicit, UI-safe catalog states. */
public final class CatalogRepository {
    private CatalogRepository() {}

    public static CatalogSnapshot load(CatalogProvider provider, long fetchedAtEpochMillis) {
        if (provider == null) {
            return unavailable("No approved provider configured", fetchedAtEpochMillis);
        }
        String sourceName = "Unidentified provider";
        try {
            String suppliedName = provider.getSourceName();
            if (suppliedName != null && !suppliedName.trim().isEmpty()) {
                sourceName = suppliedName.trim();
            }
            List<Game> games = provider.loadGames();
            if (games == null || games.isEmpty()) {
                return new CatalogSnapshot(CatalogSnapshot.State.EMPTY, sourceName,
                    fetchedAtEpochMillis, Collections.emptyList());
            }
            return new CatalogSnapshot(CatalogSnapshot.State.READY, sourceName,
                fetchedAtEpochMillis, games);
        } catch (Exception exception) {
            return unavailable(sourceName, fetchedAtEpochMillis);
        }
    }

    private static CatalogSnapshot unavailable(String sourceName, long fetchedAtEpochMillis) {
        return new CatalogSnapshot(CatalogSnapshot.State.SOURCE_UNAVAILABLE, sourceName,
            fetchedAtEpochMillis, Collections.emptyList());
    }
}
