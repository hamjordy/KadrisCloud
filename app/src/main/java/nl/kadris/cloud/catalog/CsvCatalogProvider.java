package nl.kadris.cloud.catalog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reads a locally maintained CSV catalog. The file must come from a source
 * the app operator is authorized to use; this parser does not verify rights
 * or cloud entitlements. Expected columns: id,title,genre,platforms,availability.
 */
public final class CsvCatalogProvider implements CatalogProvider {
    private final String sourceName;
    private final InputStream input;

    public CsvCatalogProvider(String sourceName, InputStream input) {
        if (sourceName == null || sourceName.trim().isEmpty()) {
            throw new IllegalArgumentException("sourceName must not be blank");
        }
        if (input == null) throw new IllegalArgumentException("input must not be null");
        this.sourceName = sourceName.trim();
        this.input = input;
    }

    @Override public String getSourceName() { return sourceName; }

    @Override public List<Game> loadGames() throws IOException {
        List<Game> games = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) return games;
            List<String> columns = parseRow(header);
            List<String> expected = Arrays.asList(
                "id", "title", "genre", "platforms", "availability");
            if (!columns.equals(expected)) {
                throw new IOException("Unexpected catalog CSV header");
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;
                try {
                    List<String> cells = parseRow(line);
                    if (cells.size() != 5) throw new IllegalArgumentException("Expected 5 columns");
                    List<String> platforms = new ArrayList<>();
                    if (!cells.get(3).trim().isEmpty()) {
                        for (String platform : cells.get(3).split("\\|")) {
                            if (!platform.trim().isEmpty()) platforms.add(platform.trim());
                        }
                    }
                    CloudAvailability availability =
                        CloudAvailability.valueOf(cells.get(4).trim().toUpperCase(java.util.Locale.ROOT));
                    games.add(new Game(cells.get(0), cells.get(1), cells.get(2), platforms, availability));
                } catch (RuntimeException exception) {
                    throw new IOException("Invalid catalog CSV at line " + lineNumber, exception);
                }
            }
        }
        return games;
    }

    private static List<String> parseRow(String line) throws IOException {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        if (quoted) throw new IOException("Unclosed quoted CSV field");
        cells.add(cell.toString());
        return cells;
    }
}
