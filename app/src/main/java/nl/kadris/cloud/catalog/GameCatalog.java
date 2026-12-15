package nl.kadris.cloud.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Comparator;

/** Small, source-agnostic catalog operations; remote data providers can be added separately. */
public final class GameCatalog {
    private GameCatalog() {}

    public static List<Game> search(List<Game> games, String query) {
        if (games == null || games.isEmpty()) return Collections.emptyList();
        List<Game> matches = new ArrayList<>();
        for (Game game : games) {
            if (game != null && game.matches(query)) matches.add(game);
        }
        return Collections.unmodifiableList(matches);
    }

    /**
     * Filters without upgrading UNKNOWN availability to a positive claim.
     * A null availability or blank platform means "do not filter by that field".
     */
    public static List<Game> filter(List<Game> games, String query,
                                    CloudAvailability availability, String platform) {
        if (games == null || games.isEmpty()) return Collections.emptyList();
        String requestedPlatform = platform == null ? "" : platform.trim().toLowerCase(Locale.ROOT);
        List<Game> matches = new ArrayList<>();
        for (Game game : games) {
            if (game == null || !game.matches(query)) continue;
            if (availability != null && game.getAvailability() != availability) continue;
            if (!requestedPlatform.isEmpty()) {
                boolean platformMatches = false;
                for (String supported : game.getPlatforms()) {
                    if (supported != null && supported.trim().toLowerCase(Locale.ROOT)
                            .equals(requestedPlatform)) {
                        platformMatches = true;
                        break;
                    }
                }
                if (!platformMatches) continue;
            }
            matches.add(game);
        }
        return Collections.unmodifiableList(matches);
    }

    /** Returns an immutable alphabetically sorted copy without mutating the source catalog. */
    public static List<Game> sortByTitle(List<Game> games, boolean descending) {
        if (games == null || games.isEmpty()) return Collections.emptyList();
        List<Game> sorted = new ArrayList<>(games);
        Comparator<Game> comparator = Comparator.comparing(
            game -> game.getTitle().toLowerCase(Locale.ROOT));
        if (descending) comparator = comparator.reversed();
        sorted.sort(comparator);
        return Collections.unmodifiableList(sorted);
    }

    public static List<Game> confirmedAvailable(List<Game> games) {
        if (games == null || games.isEmpty()) return Collections.emptyList();
        List<Game> matches = new ArrayList<>();
        for (Game game : games) {
            if (game != null && game.getAvailability() == CloudAvailability.AVAILABLE) {
                matches.add(game);
            }
        }
        return Collections.unmodifiableList(matches);
    }
}
