package nl.kadris.cloud.catalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Immutable catalog entry. It does not imply ownership or subscription entitlement. */
public final class Game {
    private final String id;
    private final String title;
    private final String genre;
    private final List<String> platforms;
    private final CloudAvailability availability;

    public Game(String id, String title, String genre, List<String> platforms,
                CloudAvailability availability) {
        this.id = requireText(id, "id");
        this.title = requireText(title, "title");
        this.genre = genre == null ? "" : genre.trim();
        this.platforms = Collections.unmodifiableList(new ArrayList<>(
            platforms == null ? Collections.emptyList() : platforms));
        this.availability = Objects.requireNonNull(availability, "availability");
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public List<String> getPlatforms() { return platforms; }
    public CloudAvailability getAvailability() { return availability; }

    public boolean matches(String query) {
        if (query == null || query.trim().isEmpty()) return true;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (title.toLowerCase(Locale.ROOT).contains(needle)
                || genre.toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        for (String platform : platforms) {
            if (platform != null && platform.toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
