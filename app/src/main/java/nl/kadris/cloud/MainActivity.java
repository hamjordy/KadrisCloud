package nl.kadris.cloud;

import android.app.Activity;
import android.content.Intent;
import java.io.InputStream;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import nl.kadris.cloud.catalog.Game;
import nl.kadris.cloud.catalog.GameCatalog;
import nl.kadris.cloud.catalog.CatalogRepository;
import nl.kadris.cloud.catalog.CatalogSnapshot;
import nl.kadris.cloud.catalog.CsvCatalogProvider;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(8, 11, 23);
    private static final int PANEL = Color.rgb(19, 25, 44);
    private static final int PANEL_FOCUS = Color.rgb(42, 35, 75);
    private static final int PURPLE = Color.rgb(139, 102, 255);
    private static final int WHITE = Color.rgb(245, 247, 255);
    private static final int MUTED = Color.rgb(157, 168, 194);
    private static final String[] DESTINATIONS = {
        "Home", "Ontdekken", "Bibliotheek", "Favorieten", "Sessies", "Account", "Instellingen"
    };

    private LinearLayout root;
    private LinearLayout navigation;
    private LinearLayout content;
    private int selectedDestination = 0;
    private static final int REQUEST_IMPORT_CATALOG = 701;
    private CatalogSnapshot importedCatalog;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        if (state != null) selectedDestination = state.getInt("destination", 0);
        restoreImportedCatalog();
        buildApplication();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("destination", selectedDestination);
        super.onSaveInstanceState(out);
    }

    private void buildApplication() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(28), dp(18), dp(28), dp(20));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView brand = text("KADRIS", 17, WHITE, true);
        header.addView(brand);
        TextView cloud = text(" CLOUD", 17, PURPLE, true);
        header.addView(cloud);
        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView accountState = text("ACCOUNT NIET GEKOPPELD", 11, MUTED, true);
        header.addView(accountState);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        navScroll.setFillViewport(false);
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, dp(58));
        navParams.topMargin = dp(12);
        root.addView(navScroll, navParams);
        navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navScroll.addView(navigation);

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        pageScroll.setClipToPadding(false);
        pageScroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1);
        contentParams.topMargin = dp(12);
        root.addView(pageScroll, contentParams);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFocusable(false);
        content.setPadding(0, 0, 0, dp(18));
        pageScroll.addView(content, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        renderNavigation();
        renderPage();
        navigation.post(() -> {
            View selected = navigation.getChildAt(selectedDestination);
            if (selected != null) selected.requestFocus();
        });
    }

    private void renderNavigation() {
        navigation.removeAllViews();
        for (int i = 0; i < DESTINATIONS.length; i++) {
            final int destination = i;
            TextView item = text(DESTINATIONS[i], 14, i == selectedDestination ? WHITE : MUTED, true);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(17), dp(10), dp(17), dp(10));
            item.setFocusable(true);
            item.setClickable(true);
            item.setBackground(navBackground(i == selectedDestination, false));
            item.setOnClickListener(v -> {
                selectedDestination = destination;
                renderNavigation();
                renderPage();
            });
            item.setOnFocusChangeListener((v, focused) ->
                item.setBackground(navBackground(destination == selectedDestination, focused)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(46));
            p.setMargins(0, 0, dp(8), 0);
            navigation.addView(item, p);
        }
    }

    private GradientDrawable navBackground(boolean selected, boolean focused) {
        int fill = focused ? PANEL_FOCUS : (selected ? Color.rgb(35, 31, 62) : BG);
        int stroke = focused ? PURPLE : (selected ? Color.rgb(75, 62, 125) : BG);
        return rounded(fill, stroke, 12);
    }

    private void renderPage() {
        content.removeAllViews();
        switch (selectedDestination) {
            case 1: renderDiscover(); break;
            case 2: renderLibrary(); break;
            case 3: renderFavorites(); break;
            case 4: renderSessions(); break;
            case 5: renderAccount(); break;
            case 6: renderSettings(); break;
            default: renderHome();
        }
    }

    private void renderHome() {
        content.addView(text("JOUW CLOUDGAMING HUB", 12, PURPLE, true));
        content.addView(text("Jouw games. Eén plek.", 32, WHITE, true), top(8));
        content.addView(text("Een eigen overzicht voor cloudgaming, bibliotheek en speelsessies.", 15, MUTED, false), top(7));

        LinearLayout hero = panel();
        hero.setPadding(dp(24), dp(22), dp(24), dp(22));
        hero.addView(text("DIRECT NAAR CLOUDGAMING", 12, PURPLE, true));
        hero.addView(text("Xbox Cloud Gaming", 25, WHITE, true), top(8));
        hero.addView(text("Start via de officiële Xbox-route. Je accountgegevens blijven bij Microsoft.", 15, MUTED, false), top(7));
        Button launch = actionButton("OPEN XBOX CLOUD GAMING");
        launch.setOnClickListener(v -> openXboxCloud());
        hero.addView(launch, top(16));
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, -2);
        heroParams.topMargin = dp(22);
        content.addView(hero, heroParams);

        content.addView(text("SNEL NAAR", 12, MUTED, true), top(22));
        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(tiles, top(10));
        tiles.addView(tile("ONTDEKKEN", "Zoek straks in de gamecatalogus", 1), weighted());
        tiles.addView(tile("BIBLIOTHEEK", "Jouw opgeslagen games", 2), weighted());
        tiles.addView(tile("SESSIES", "Jouw Kadris-speelgeschiedenis", 4), weighted());

        content.addView(text("SYSTEEMSTATUS", 12, MUTED, true), top(22));
        content.addView(text("Microsoft-account: niet gekoppeld", 14, WHITE, false), top(8));
        content.addView(text("Abonnement: onbekend  •  Catalogus: nog niet aangesloten", 13, MUTED, false), top(5));
    }

    private void renderDiscover() {
        pageHeading("Ontdekken", "Zoek straks in één overzicht naar cloudgames.");
        TextView label = text("ZOEK IN DE GAMECATALOGUS", 11, PURPLE, true);
        content.addView(label, top(20));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("Zoek op gametitel of genre");
        search.setPadding(dp(16), dp(12), dp(16), dp(12));
        search.setBackground(rounded(PANEL, Color.rgb(75, 62, 125), 12));
        search.setSingleLine(true);
        content.addView(search, top(8));

        Button importButton = actionButton("IMPORTEER CATALOGUS-CSV");
        importButton.setOnClickListener(v -> openCatalogPicker());
        content.addView(importButton, top(12));

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results, top(12));
        renderCatalogResults("", results);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderCatalogResults(s == null ? "" : s.toString(), results);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        infoCard("BESCHIKBAARHEID", "Wordt niet geraden", "Een game krijgt alleen de status beschikbaar na bevestiging uit een betrouwbare, actuele bron. Onbekend blijft onbekend.");
    }

    private void renderCatalogResults(String query, LinearLayout results) {
        results.removeAllViews();
        CatalogSnapshot snapshot = importedCatalog != null ? importedCatalog
            : CatalogRepository.load(null, System.currentTimeMillis());
        java.util.List<Game> matches = GameCatalog.search(snapshot.getGames(), query);
        if (snapshot.getState() != CatalogSnapshot.State.READY) {
            String title = snapshot.getState() == CatalogSnapshot.State.SOURCE_UNAVAILABLE
                ? "Geen goedgekeurde gegevensbron"
                : "Catalogus nog niet gevuld";
            infoCardIn(results, "CATALOGUSSTATUS", title,
                "Status: " + snapshot.getState().name() + ". " + snapshot.getSourceName()
                + ". De zoekfunctie is aangesloten op het catalogusmodel, maar er is nog geen toegestane gamefeed geconfigureerd. Daarom tonen we geen verzonnen games.");
            return;
        }
        if (matches.isEmpty()) {
            infoCardIn(results, "ZOEKRESULTATEN", "Geen resultaten",
                "Er zijn geen games gevonden die bij deze zoekopdracht passen.");
            return;
        }
        for (Game game : matches) {
            addGameCard(results, game, () -> renderCatalogResults(query, results));
        }
    }

    private void openCatalogPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_IMPORT_CATALOG);
        } catch (Exception exception) {
            Toast.makeText(this, "Bestandskiezer is niet beschikbaar.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT_CATALOG || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // Some document providers do not offer persistable grants; the current import can still work.
        }
        getSharedPreferences("kadris_catalog", MODE_PRIVATE).edit()
            .putString("catalog_uri", uri.toString()).apply();
        loadCatalogFromUri(uri, true);
    }

    private void restoreImportedCatalog() {
        String savedUri = getSharedPreferences("kadris_catalog", MODE_PRIVATE)
            .getString("catalog_uri", null);
        if (savedUri == null || savedUri.trim().isEmpty()) return;
        try {
            loadCatalogFromUri(Uri.parse(savedUri), false);
        } catch (Exception ignored) {
            importedCatalog = null;
        }
    }

    private void loadCatalogFromUri(Uri uri, boolean showResult) {
        try {
            InputStream input = getContentResolver().openInputStream(uri);
            if (input == null) throw new java.io.IOException("Bestand kon niet worden geopend");
            importedCatalog = CatalogRepository.load(
                new CsvCatalogProvider("Lokale CSV-import", input), System.currentTimeMillis());
            if (showResult) {
                if (importedCatalog.getState() == CatalogSnapshot.State.SOURCE_UNAVAILABLE) {
                    Toast.makeText(this, "CSV kon niet worden ingelezen. Controleer het CSV-formaat.",
                        Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, importedCatalog.getGames().size() + " games ingelezen.",
                        Toast.LENGTH_LONG).show();
                }
            }
        } catch (Exception exception) {
            importedCatalog = null;
            getSharedPreferences("kadris_catalog", MODE_PRIVATE).edit()
                .remove("catalog_uri").apply();
            if (showResult) {
                Toast.makeText(this, "CSV-import mislukt: " + exception.getMessage(),
                    Toast.LENGTH_LONG).show();
            }
        }
        if (selectedDestination == 1 || selectedDestination == 2 || selectedDestination == 3) {
            renderPage();
        }
    }

    private void infoCardIn(LinearLayout parent, String heading, String title, String detail) {
        LinearLayout card = panel();
        card.setPadding(dp(20), dp(17), dp(20), dp(17));
        card.addView(text(heading, 11, PURPLE, true));
        card.addView(text(title, 19, WHITE, true), top(7));
        card.addView(text(detail, 14, MUTED, false), top(6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8);
        parent.addView(card, p);
    }

    private void renderLibrary() {
        pageHeading("Bibliotheek", "Alle games uit de momenteel geïmporteerde catalogus.");
        if (importedCatalog == null || importedCatalog.getState() != CatalogSnapshot.State.READY) {
            infoCard("MIJN GAMES", "Nog geen catalogus geladen",
                "Importeer eerst een CSV-bestand via Ontdekken. Er worden geen voorbeeldgames verzonnen.");
            return;
        }
        java.util.List<Game> games = importedCatalog.getGames();
        infoCard("CATALOGUS", games.size() + " game(s)", "Bron: " + importedCatalog.getSourceName()
            + ". Beschikbaarheid wordt overgenomen uit het bestand en is niet automatisch door Microsoft geverifieerd.");
        for (Game game : games) addGameCard(content, game, () -> renderPage());
    }

    private void renderFavorites() {
        pageHeading("Favorieten", "Bewaar games die je later wilt spelen.");
        Set<String> favorites = getFavoriteIds();
        if (favorites.isEmpty()) {
            infoCard("FAVORIETEN", "Nog niets opgeslagen",
                "Voeg een game toe vanuit Ontdekken of Bibliotheek.");
            return;
        }
        if (importedCatalog == null || importedCatalog.getState() != CatalogSnapshot.State.READY) {
            infoCard("OPGESLAGEN", favorites.size() + " game-ID(s)",
                "Je favorieten zijn lokaal bewaard. Importeer de bijbehorende catalogus opnieuw om titels te tonen.");
            return;
        }
        java.util.List<Game> savedGames = new java.util.ArrayList<>();
        for (Game game : importedCatalog.getGames()) {
            if (favorites.contains(game.getId())) savedGames.add(game);
        }
        infoCard("OPGESLAGEN", savedGames.size() + " game(s) in deze catalogus",
            "Favorieten worden lokaal op dit apparaat bewaard.");
        if (savedGames.isEmpty()) {
            infoCard("CATALOGUS", "Geen overeenkomende titels",
                "De opgeslagen favorieten-ID's staan niet in de huidige CSV-catalogus.");
            return;
        }
        for (Game game : savedGames) addGameCard(content, game, () -> renderPage());
    }

    private void addGameCard(LinearLayout parent, Game game, Runnable refresh) {
        LinearLayout card = panel();
        card.setPadding(dp(18), dp(15), dp(18), dp(15));
        card.addView(text(game.getGenre().isEmpty() ? "GENRE ONBEKEND" : game.getGenre(), 11, PURPLE, true));
        card.addView(text(game.getTitle(), 19, WHITE, true), top(6));
        card.addView(text("Beschikbaarheid: " + game.getAvailability().name(), 13, MUTED, false), top(5));
        String platforms = game.getPlatforms().isEmpty() ? "Platform niet opgegeven"
            : android.text.TextUtils.join(" • ", game.getPlatforms());
        card.addView(text(platforms, 12, MUTED, false), top(5));
        Button favorite = actionButton(isFavorite(game.getId())
            ? "VERWIJDER FAVORIET" : "VOEG TOE AAN FAVORIETEN");
        favorite.setOnClickListener(v -> {
            toggleFavorite(game.getId());
            refresh.run();
        });
        card.addView(favorite, top(10));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(8);
        parent.addView(card, cardParams);
    }

    private Set<String> getFavoriteIds() {
        Set<String> stored = getSharedPreferences("kadris_library", MODE_PRIVATE)
            .getStringSet("favorite_ids", Collections.emptySet());
        return new HashSet<>(stored);
    }

    private boolean isFavorite(String gameId) {
        return getFavoriteIds().contains(gameId);
    }

    private void toggleFavorite(String gameId) {
        Set<String> favorites = getFavoriteIds();
        if (!favorites.add(gameId)) favorites.remove(gameId);
        getSharedPreferences("kadris_library", MODE_PRIVATE).edit()
            .putStringSet("favorite_ids", favorites).apply();
    }

    private void renderSessions() {
        pageHeading("Speelsessies", "Registreer je eigen speelmomenten in Kadris Cloud.");
        SharedPreferences prefs = getSharedPreferences("kadris_sessions", MODE_PRIVATE);
        long startedAt = prefs.getLong("active_started_at", 0L);
        long totalMillis = prefs.getLong("total_duration_ms", 0L);
        int sessionCount = prefs.getInt("session_count", 0);
        long lastDuration = prefs.getLong("last_duration_ms", 0L);

        boolean active = startedAt > 0L;
        String status = active
            ? "Sessie loopt • gestart " + formatDuration(Math.max(0L, System.currentTimeMillis() - startedAt))
            : "Geen actieve sessie";
        infoCard("HUIDIGE SESSIE", status,
            "Deze registratie wordt lokaal op dit apparaat bijgehouden. Het is geen officiële Xbox-speeltijd.");

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button start = actionButton("START SESSIE");
        start.setEnabled(!active);
        start.setAlpha(active ? 0.45f : 1f);
        start.setOnClickListener(v -> {
            prefs.edit().putLong("active_started_at", System.currentTimeMillis()).apply();
            renderPage();
        });
        Button stop = actionButton("STOP SESSIE");
        stop.setEnabled(active);
        stop.setAlpha(active ? 1f : 0.45f);
        stop.setOnClickListener(v -> {
            long begin = prefs.getLong("active_started_at", 0L);
            if (begin > 0L) {
                long duration = Math.max(0L, System.currentTimeMillis() - begin);
                prefs.edit()
                    .putLong("active_started_at", 0L)
                    .putLong("last_duration_ms", duration)
                    .putLong("total_duration_ms", prefs.getLong("total_duration_ms", 0L) + duration)
                    .putInt("session_count", prefs.getInt("session_count", 0) + 1)
                    .apply();
            }
            renderPage();
        });
        controls.addView(start, new LinearLayout.LayoutParams(0, dp(54), 1f));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(54), 1f);
        stopParams.leftMargin = dp(10);
        controls.addView(stop, stopParams);
        content.addView(controls, top(14));

        infoCard("TOTAAL", formatDuration(totalMillis),
            sessionCount + " afgeronde sessie(s) geregistreerd op dit apparaat.");
        infoCard("LAATSTE SESSIE", sessionCount == 0 ? "Nog geen afgeronde sessie" : formatDuration(lastDuration),
            "Alleen sessies die je zelf start en stopt worden geregistreerd.");
    }

    private String formatDuration(long millis) {
        long minutes = millis / 60000L;
        long hours = minutes / 60L;
        long remainingMinutes = minutes % 60L;
        if (hours > 0L) return hours + " uur " + remainingMinutes + " min";
        return minutes + " min";
    }

    private void renderAccount() {
        pageHeading("Account", "Beheer de verbinding met je Microsoft-account.");
        infoCard("MICROSOFT", "Niet gekoppeld", "Veilige aanmelding wordt pas toegevoegd wanneer de juiste officiële app-flow en machtigingen zijn vastgesteld.");
        infoCard("ABONNEMENT", "Status onbekend", "We tonen nooit een abonnement als geverifieerd zonder betrouwbare, toegestane bevestiging.");
    }

    private void renderSettings() {
        pageHeading("Instellingen", "Voorkeuren en apparaatinformatie.");
        infoCard("APP-VERSIE", "Kadris Cloud 0.1.0", "Vroege ontwikkelversie. Nog niet geschikt als release.");
        infoCard("APPARAAT", "Platform: Android", "TV- en telefoonindeling worden stapsgewijs getest.");

        String[] network = readNetworkStatus();
        infoCard("NETWERKDIAGNOSTIEK", network[0], network[1]);
        infoCard("DIAGNOSTIEKDETAIL", "Wat wordt gecontroleerd?",
            "Dit leest de netwerkstatus van Android: verbindingstype en of Android internet als gevalideerd markeert. Het meet nog geen ping, packet loss of streamsnelheid.");
    }

    private String[] readNetworkStatus() {
        ConnectivityManager manager =
            (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager == null) {
            return new String[] {"Netwerkstatus niet beschikbaar",
                "Android heeft geen netwerkdiagnostiekservice beschikbaar gesteld."};
        }

        Network active = manager.getActiveNetwork();
        if (active == null) {
            return new String[] {"Niet verbonden",
                "Android meldt momenteel geen actieve netwerkverbinding."};
        }

        NetworkCapabilities capabilities = manager.getNetworkCapabilities(active);
        if (capabilities == null) {
            return new String[] {"Verbinding onbekend",
                "Er is een actieve verbinding, maar Android kon de details niet uitlezen."};
        }

        String type;
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            type = "Ethernet (netwerkkabel)";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            type = "Wifi";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            type = "Mobiel netwerk";
        } else {
            type = "Ander verbindingstype";
        }

        boolean internet = capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET);
        boolean validated = capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        String status = validated ? "Internetverbinding gevalideerd"
            : (internet ? "Internet beschikbaar, nog niet gevalideerd"
                        : "Geen internettoegang bevestigd");
        return new String[] {type + " • " + status,
            "Netwerktype en internetstatus zijn door Android gerapporteerd. Dit is geen snelheidstest."};
    }

    private void pageHeading(String heading, String subtitle) {
        content.addView(text(heading, 30, WHITE, true));
        content.addView(text(subtitle, 15, MUTED, false), top(7));
    }

    private void infoCard(String heading, String title, String detail) {
        LinearLayout card = panel();
        card.setPadding(dp(20), dp(17), dp(20), dp(17));
        card.addView(text(heading, 11, PURPLE, true));
        card.addView(text(title, 19, WHITE, true), top(7));
        card.addView(text(detail, 14, MUTED, false), top(6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(14);
        content.addView(card, p);
    }

    private View tile(String heading, String detail, int destination) {
        LinearLayout card = panel();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setFocusable(true);
        card.setClickable(true);
        card.addView(text(heading, 12, PURPLE, true));
        card.addView(text(detail, 14, WHITE, true), top(8));
        card.setOnClickListener(v -> {
            selectedDestination = destination;
            renderNavigation();
            renderPage();
        });
        card.setOnFocusChangeListener((v, focused) ->
            card.setBackground(rounded(focused ? PANEL_FOCUS : PANEL, focused ? PURPLE : Color.rgb(39, 47, 72), 14)));
        return card;
    }

    private LinearLayout.LayoutParams weighted() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(112), 1);
        p.setMargins(0, 0, dp(10), 0);
        return p;
    }

    private Button actionButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.setBackground(rounded(PURPLE, PURPLE, 10));
        b.setFocusable(true);
        b.setOnFocusChangeListener((v, focused) ->
            b.setBackground(rounded(focused ? Color.rgb(160, 132, 255) : PURPLE, WHITE, 10)));
        return b;
    }

    private void openXboxCloud() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.xbox.com/play")));
        } catch (Exception e) {
            Toast.makeText(this, "Xbox Cloud Gaming kan niet worden geopend op dit apparaat.", Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout panel() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(rounded(PANEL, Color.rgb(39, 47, 72), 14));
        return l;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable rounded(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(margin);
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
