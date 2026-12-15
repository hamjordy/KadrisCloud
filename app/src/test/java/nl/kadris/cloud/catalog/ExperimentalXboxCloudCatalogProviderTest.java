package nl.kadris.cloud.catalog;

import org.json.JSONArray;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class ExperimentalXboxCloudCatalogProviderTest {
    @Test public void siglParserSkipsMetadataAndDeduplicatesProductIds() throws Exception {
        JSONArray input = new JSONArray()
            .put(new org.json.JSONObject().put("id", "metadata").put("type", "Sigl"))
            .put(new org.json.JSONObject().put("id", "GAME-1"))
            .put(new org.json.JSONObject().put("id", "GAME-1"))
            .put(new org.json.JSONObject().put("id", " "))
            .put("unexpected");
        List<String> ids = ExperimentalXboxCloudCatalogProvider.parseProductIds(input);
        assertEquals(1, ids.size());
        assertEquals("GAME-1", ids.get(0));
    }

    @Test public void hydrationMapsOnlyRequestedTitlesAndKeepsCloudPlatform() throws Exception {
        String json = new org.json.JSONObject()
            .put("GAME-1", new org.json.JSONObject()
                .put("ProductTitle", "Example Cloud Game")
                .put("ProductGenre", "Action"))
            .put("GAME-2", new org.json.JSONObject().put("ProductTitle", "Not requested"))
            .toString();
        List<Game> games = ExperimentalXboxCloudCatalogProvider.parseHydratedGames(
            json, new JSONArray().put("GAME-1"));
        assertEquals(1, games.size());
        assertEquals("Example Cloud Game", games.get(0).getTitle());
        assertEquals("Action", games.get(0).getGenre());
        assertTrue(games.get(0).getPlatforms().contains("Xbox Cloud Gaming"));
        assertEquals(CloudAvailability.AVAILABLE, games.get(0).getAvailability());
    }

    @Test public void hydrationSkipsMissingOrUntitledProducts() throws Exception {
        String json = new org.json.JSONObject()
            .put("NO-TITLE", new org.json.JSONObject().put("ProductGenre", "Puzzle"))
            .toString();
        List<Game> games = ExperimentalXboxCloudCatalogProvider.parseHydratedGames(
            json, new JSONArray().put("NO-TITLE").put("MISSING"));
        assertTrue(games.isEmpty());
    }

    @Test(expected = org.json.JSONException.class)
    public void malformedHydrationJsonIsRejected() throws Exception {
        ExperimentalXboxCloudCatalogProvider.parseHydratedGames("{broken", new JSONArray());
    }
}
