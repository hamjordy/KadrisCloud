package nl.kadris.cloud.catalog;

import java.util.List;

/**
 * Boundary for an explicitly approved catalog source.
 * Implementations must use a documented, authorized feed and truthful availability data.
 */
public interface CatalogProvider {
    String getSourceName();
    List<Game> loadGames() throws Exception;
}
