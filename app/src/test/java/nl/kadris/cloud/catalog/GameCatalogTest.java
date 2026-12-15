package nl.kadris.cloud.catalog;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class GameCatalogTest {
    private Game game(String id, String title, String genre, CloudAvailability availability) {
        return new Game(id, title, genre, Arrays.asList("Android TV"), availability);
    }

    @Test public void searchMatchesTitleCaseInsensitively() {
        List<Game> games = Arrays.asList(
            game("1", "Forza Horizon", "Racing", CloudAvailability.UNKNOWN),
            game("2", "Halo", "Shooter", CloudAvailability.AVAILABLE));
        assertEquals("Forza Horizon", GameCatalog.search(games, "FORZA").get(0).getTitle());
    }

    @Test public void unknownAvailabilityIsNeverReportedAsAvailable() {
        List<Game> games = Arrays.asList(
            game("1", "Known", "Action", CloudAvailability.AVAILABLE),
            game("2", "Unknown", "Action", CloudAvailability.UNKNOWN),
            game("3", "No", "Action", CloudAvailability.UNAVAILABLE));
        List<Game> available = GameCatalog.confirmedAvailable(games);
        assertEquals(1, available.size());
        assertEquals("Known", available.get(0).getTitle());
    }

    @Test public void emptyAndNullCatalogsAreSafe() {
        assertTrue(GameCatalog.search(null, "x").isEmpty());
        assertTrue(GameCatalog.confirmedAvailable(Collections.emptyList()).isEmpty());
    }

    @Test public void blankTitleIsRejected() {
        try {
            game("1", "  ", "Action", CloudAvailability.UNKNOWN);
            fail("Expected validation error");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("title"));
        }
    }
}
