package nl.kadris.cloud.catalog;

import org.junit.Test;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class CatalogRepositoryTest {
    private Game sample() {
        return new Game("g1", "Example Game", "Action",
            Collections.singletonList("Android TV"), CloudAvailability.UNKNOWN);
    }

    @Test public void missingProviderIsUnavailableNotSuccessfulEmpty() {
        CatalogSnapshot result = CatalogRepository.load(null, 50L);
        assertEquals(CatalogSnapshot.State.SOURCE_UNAVAILABLE, result.getState());
        assertTrue(result.getGames().isEmpty());
    }

    @Test public void providerGamesBecomeReadyWithSourceMetadata() {
        CatalogSnapshot result = CatalogRepository.load(new CatalogProvider() {
            @Override public String getSourceName() { return "Approved feed"; }
            @Override public List<Game> loadGames() { return Collections.singletonList(sample()); }
        }, 75L);
        assertEquals(CatalogSnapshot.State.READY, result.getState());
        assertEquals("Approved feed", result.getSourceName());
        assertEquals(75L, result.getFetchedAtEpochMillis());
        assertEquals(1, result.getGames().size());
        assertEquals(CloudAvailability.UNKNOWN, result.getGames().get(0).getAvailability());
    }

    @Test public void emptyProviderResultIsExplicitlyEmpty() {
        CatalogSnapshot result = CatalogRepository.load(new CatalogProvider() {
            @Override public String getSourceName() { return "Approved feed"; }
            @Override public List<Game> loadGames() { return Collections.emptyList(); }
        }, 80L);
        assertEquals(CatalogSnapshot.State.EMPTY, result.getState());
    }

    @Test public void providerFailureIsUnavailable() {
        CatalogSnapshot result = CatalogRepository.load(new CatalogProvider() {
            @Override public String getSourceName() { return "Approved feed"; }
            @Override public List<Game> loadGames() throws Exception {
                throw new Exception("offline");
            }
        }, 90L);
        assertEquals(CatalogSnapshot.State.SOURCE_UNAVAILABLE, result.getState());
        assertTrue(result.getGames().isEmpty());
    }
}
