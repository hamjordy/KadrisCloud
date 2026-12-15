package nl.kadris.cloud.catalog;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.Assert.*;

public class CsvCatalogProviderTest {
    private CsvCatalogProvider provider(String csv) {
        return new CsvCatalogProvider("Curated local catalog",
            new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void parsesRowsAndPipeSeparatedPlatforms() throws Exception {
        List<Game> games = provider("id,title,genre,platforms,availability\n"
            + "g1,Example Game,Action,Android TV|Web,UNKNOWN\n").loadGames();
        assertEquals(1, games.size());
        assertEquals("Example Game", games.get(0).getTitle());
        assertEquals(2, games.get(0).getPlatforms().size());
        assertEquals(CloudAvailability.UNKNOWN, games.get(0).getAvailability());
    }

    @Test public void supportsQuotedCommasAndEscapedQuotes() throws Exception {
        List<Game> games = provider("id,title,genre,platforms,availability\n"
            + "g1,\"A Game, \"\"Deluxe\"\"\",RPG,,UNAVAILABLE\n").loadGames();
        assertEquals("A Game, \"Deluxe\"", games.get(0).getTitle());
    }

    @Test public void headerOnlyCatalogIsEmpty() throws Exception {
        assertTrue(provider("id,title,genre,platforms,availability\n").loadGames().isEmpty());
    }

    @Test(expected = java.io.IOException.class)
    public void rejectsUnknownAvailability() throws Exception {
        provider("id,title,genre,platforms,availability\ng1,Game,Action,,MAYBE\n").loadGames();
    }

    @Test(expected = java.io.IOException.class)
    public void rejectsUnexpectedHeader() throws Exception {
        provider("title,id,genre,platforms,availability\n").loadGames();
    }
}
