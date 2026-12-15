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

    @Test public void searchMatchesSupportedPlatform() {
        List<Game> games = Arrays.asList(
            new Game("1", "Forza", "Racing", Arrays.asList("Android TV", "Xbox Cloud Gaming"),
                CloudAvailability.UNKNOWN),
            new Game("2", "Halo", "Shooter", Arrays.asList("Android Phone"),
                CloudAvailability.UNKNOWN));
        List<Game> matches = GameCatalog.search(games, "CLOUD GAMING");
        assertEquals(1, matches.size());
        assertEquals("Forza", matches.get(0).getTitle());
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

    @Test public void filterCombinesSearchAvailabilityAndPlatformCaseInsensitively() {
        List<Game> games = Arrays.asList(
            new Game("1", "Forza", "Racing", Arrays.asList("Android TV"), CloudAvailability.AVAILABLE),
            new Game("2", "Forza Mobile", "Racing", Arrays.asList("Android Phone"), CloudAvailability.AVAILABLE),
            new Game("3", "Forza Unknown", "Racing", Arrays.asList("Android TV"), CloudAvailability.UNKNOWN));
        List<Game> filtered = GameCatalog.filter(games, "forza", CloudAvailability.AVAILABLE, "android tv");
        assertEquals(1, filtered.size());
        assertEquals("Forza", filtered.get(0).getTitle());
    }

    @Test public void filterWithUnknownAvailabilityDoesNotIncludeConfirmedAvailable() {
        List<Game> games = Arrays.asList(
            game("1", "Known", "Action", CloudAvailability.AVAILABLE),
            game("2", "Unknown", "Action", CloudAvailability.UNKNOWN));
        List<Game> filtered = GameCatalog.filter(games, "", CloudAvailability.UNKNOWN, null);
        assertEquals(1, filtered.size());
        assertEquals("Unknown", filtered.get(0).getTitle());
    }

    @Test public void filterResultsAreImmutableAndNullCatalogIsSafe() {
        assertTrue(GameCatalog.filter(null, "", null, "").isEmpty());
        List<Game> filtered = GameCatalog.filter(
            Collections.singletonList(game("1", "Halo", "Shooter", CloudAvailability.UNKNOWN)),
            "", null, null);
        try {
            filtered.clear();
            fail("Expected immutable result");
        } catch (UnsupportedOperationException expected) {
            // Expected: callers cannot mutate catalog results.
        }
    }

    @Test public void sortByTitleReturnsAlphabeticalImmutableCopy() {
        List<Game> source = Arrays.asList(
            game("1", "Zelda", "Adventure", CloudAvailability.UNKNOWN),
            game("2", "Halo", "Shooter", CloudAvailability.UNKNOWN),
            game("3", "Forza", "Racing", CloudAvailability.UNKNOWN));
        List<Game> sorted = GameCatalog.sortByTitle(source, false);
        assertEquals(Arrays.asList("Forza", "Halo", "Zelda"),
            Arrays.asList(sorted.get(0).getTitle(), sorted.get(1).getTitle(), sorted.get(2).getTitle()));
        assertEquals("Zelda", source.get(0).getTitle());
        try {
            sorted.clear();
            fail("Expected immutable result");
        } catch (UnsupportedOperationException expected) { }
    }

    @Test public void sortByTitleSupportsDescendingAndNullInput() {
        assertTrue(GameCatalog.sortByTitle(null, false).isEmpty());
        List<Game> sorted = GameCatalog.sortByTitle(Arrays.asList(
            game("1", "Forza", "Racing", CloudAvailability.UNKNOWN),
            game("2", "Halo", "Shooter", CloudAvailability.UNKNOWN)), true);
        assertEquals("Halo", sorted.get(0).getTitle());
        assertEquals("Forza", sorted.get(1).getTitle());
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
