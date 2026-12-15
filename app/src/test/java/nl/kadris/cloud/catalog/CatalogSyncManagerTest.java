package nl.kadris.cloud.catalog;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Collections;
import java.util.List;

public class CatalogSyncManagerTest {
    private static final class MemoryStore implements CatalogSnapshotStore {
        CatalogSnapshot value;
        @Override public CatalogSnapshot read() { return value; }
        @Override public void write(CatalogSnapshot snapshot) { value = snapshot; }
    }

    private CatalogProvider provider(final boolean fail) {
        return new CatalogProvider() {
            @Override public String getSourceName() { return "Approved feed"; }
            @Override public List<Game> loadGames() throws Exception {
                if (fail) throw new Exception("offline");
                return Collections.singletonList(new Game("g1", "Example", "Action",
                    Collections.<String>emptyList(), CloudAvailability.UNKNOWN));
            }
        };
    }

    @Test public void refreshStoresSuccessfulSnapshot() {
        MemoryStore store = new MemoryStore();
        CatalogSnapshot result = new CatalogSyncManager(provider(false), store, 1000L).refresh(100L);
        assertEquals(CatalogSnapshot.State.READY, result.getState());
        assertSame(result, store.value);
    }

    @Test public void failedRefreshKeepsCachedGamesAndMarksThemStale() {
        MemoryStore store = new MemoryStore();
        new CatalogSyncManager(provider(false), store, 1000L).refresh(100L);
        CatalogSnapshot result = new CatalogSyncManager(provider(true), store, 1000L).refresh(200L);
        assertEquals(CatalogSnapshot.State.STALE, result.getState());
        assertEquals(1, result.getGames().size());
        assertEquals(100L, result.getFetchedAtEpochMillis());
    }

    @Test public void expiredCacheIsStale() {
        MemoryStore store = new MemoryStore();
        new CatalogSyncManager(provider(false), store, 1000L).refresh(100L);
        CatalogSnapshot result = new CatalogSyncManager(provider(false), store, 1000L).current(1100L);
        assertEquals(CatalogSnapshot.State.STALE, result.getState());
        assertEquals(1, result.getGames().size());
    }

    @Test public void missingCacheAndFailedSourceRemainUnavailable() {
        CatalogSnapshot result = new CatalogSyncManager(provider(true), new MemoryStore(), 1000L)
            .refresh(200L);
        assertEquals(CatalogSnapshot.State.SOURCE_UNAVAILABLE, result.getState());
    }
}
