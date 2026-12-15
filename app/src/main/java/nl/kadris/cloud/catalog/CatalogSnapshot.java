package nl.kadris.cloud.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable catalog payload with provenance. Empty data is represented explicitly;
 * source metadata must never be inferred from a game title or availability flag.
 */
public final class CatalogSnapshot {
    public enum State { READY, EMPTY, STALE, SOURCE_UNAVAILABLE }

    private final State state;
    private final String sourceName;
    private final long fetchedAtEpochMillis;
    private final List<Game> games;

    public CatalogSnapshot(State state, String sourceName, long fetchedAtEpochMillis,
                           List<Game> games) {
        if (state == null) throw new IllegalArgumentException("state must not be null");
        if (sourceName == null || sourceName.trim().isEmpty()) {
            throw new IllegalArgumentException("sourceName must not be blank");
        }
        if (fetchedAtEpochMillis < 0) {
            throw new IllegalArgumentException("fetchedAtEpochMillis must not be negative");
        }
        List<Game> safeGames = new ArrayList<>();
        if (games != null) {
            for (Game game : games) {
                if (game != null) safeGames.add(game);
            }
        }
        if (state == State.READY && safeGames.isEmpty()) {
            throw new IllegalArgumentException("READY snapshot must contain games");
        }
        if ((state == State.EMPTY || state == State.SOURCE_UNAVAILABLE)
                && !safeGames.isEmpty()) {
            throw new IllegalArgumentException("This snapshot state cannot contain games");
        }
        this.state = state;
        this.sourceName = sourceName.trim();
        this.fetchedAtEpochMillis = fetchedAtEpochMillis;
        this.games = Collections.unmodifiableList(safeGames);
    }

    public State getState() { return state; }
    public String getSourceName() { return sourceName; }
    public long getFetchedAtEpochMillis() { return fetchedAtEpochMillis; }
    public List<Game> getGames() { return games; }
}
