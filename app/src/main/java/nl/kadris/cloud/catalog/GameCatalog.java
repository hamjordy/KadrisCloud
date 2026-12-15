package nl.kadris.cloud.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
