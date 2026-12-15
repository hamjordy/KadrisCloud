package nl.kadris.cloud.catalog;

import org.junit.Test;
import java.util.Collections;
import static org.junit.Assert.*;

public class CatalogSnapshotTest {
    private Game game() {
        return new Game("game-1", "Example", "Action",
            Collections.singletonList("Android TV"), CloudAvailability.UNKNOWN);
    }

    @Test public void readySnapshotRequiresGames() {
        try {
            new CatalogSnapshot(CatalogSnapshot.State.READY, "Licensed feed", 1L,
                Collections.emptyList());
            fail("Expected validation error");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("READY"));
        }
    }

    @Test public void snapshotKeepsProvenanceAndDefensiveGameList() {
        CatalogSnapshot snapshot = new CatalogSnapshot(CatalogSnapshot.State.READY,
            "Approved provider", 123L, Collections.singletonList(game()));
        assertEquals("Approved provider", snapshot.getSourceName());
        assertEquals(123L, snapshot.getFetchedAtEpochMillis());
        assertEquals(1, snapshot.getGames().size());
        try {
            snapshot.getGames().clear();
            fail("Expected immutable list");
        } catch (UnsupportedOperationException expected) {
            // Expected: callers cannot mutate a loaded catalog snapshot.
        }
    }

    @Test public void emptySnapshotIsExplicit() {
        CatalogSnapshot snapshot = new CatalogSnapshot(CatalogSnapshot.State.EMPTY,
            "No source configured", 0L, null);
        assertEquals(CatalogSnapshot.State.EMPTY, snapshot.getState());
        assertTrue(snapshot.getGames().isEmpty());
    }

    @Test public void unavailableSourceCannotMasqueradeAsEmptySuccess() {
        try {
            new CatalogSnapshot(CatalogSnapshot.State.SOURCE_UNAVAILABLE,
                "Provider", 10L, Collections.singletonList(game()));
            fail("Expected validation error");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("cannot contain games"));
        }
    }
}
