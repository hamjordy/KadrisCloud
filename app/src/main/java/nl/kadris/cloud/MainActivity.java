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
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import nl.kadris.cloud.catalog.Game;
import nl.kadris.cloud.catalog.GameCatalog;
import nl.kadris.cloud.catalog.CloudAvailability;
import nl.kadris.cloud.catalog.CatalogSnapshot;
import android.widget.Toast;
import nl.kadris.cloud.catalog.CatalogSnapshotStore;
import nl.kadris.cloud.catalog.CatalogSyncManager;
import nl.kadris.cloud.catalog.SharedPreferencesCatalogSnapshotStore;
import nl.kadris.cloud.catalog.ExperimentalXboxCloudCatalogProvider;
import nl.kadris.cloud.account.Pkce;
import nl.kadris.cloud.account.OAuthState;
import nl.kadris.cloud.account.MicrosoftOAuthConfig;
import nl.kadris.cloud.account.MicrosoftAuthorizationRequest;
import nl.kadris.cloud.account.OAuthCallbackValidator;
import nl.kadris.cloud.account.MicrosoftDeviceCodeClient;
import nl.kadris.cloud.account.SecureTokenStore;
import nl.kadris.cloud.account.OAuthTokenMetadata;
import nl.kadris.cloud.account.XboxIdentityClient;
import nl.kadris.cloud.device.DeviceProfile;
import nl.kadris.cloud.device.ControllerProfile;
import nl.kadris.cloud.network.NetworkProbeResult;
import java.net.HttpURLConnection;
import java.net.URL;
import android.view.InputDevice;
import android.hardware.input.InputManager;
import android.view.KeyEvent;
import android.view.MotionEvent;
import nl.kadris.cloud.device.InputEventSummary;
import android.app.UiModeManager;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
    private CatalogSnapshot catalogSnapshot;
    private boolean catalogRefreshInProgress;
    private CatalogSyncManager catalogSyncManager;
    private int availabilityFilterIndex = 0;
    private int platformFilterIndex = 0;
    private boolean catalogSortDescending;
    private TextView availabilityFilterButton;
    private TextView platformFilterButton;
    private static final String[] AVAILABILITY_FILTERS = {"Alle beschikbaarheidsstatussen", "Bevestigd beschikbaar", "Bevestigd niet beschikbaar", "Onbekend"};
    private static final String[] PLATFORM_FILTERS = {"Alle platforms", "Xbox Cloud Gaming"};
    private final ExecutorService catalogExecutor = Executors.newSingleThreadExecutor();
    private static String pendingOAuthState;
    private static String pendingPkceVerifier;
    private TextView accountFeedback;
    private final ExecutorService authExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService diagnosticsExecutor = Executors.newSingleThreadExecutor();
    private TextView networkProbeFeedback;
    private TextView inputEventFeedback;
    private TextView analogInputFeedback;
    private TextView controllerStatusFeedback;
    private final InputManager.InputDeviceListener inputDeviceListener = new InputManager.InputDeviceListener() {
        @Override public void onInputDeviceAdded(int deviceId) { refreshControllerStatusIfVisible(); }
        @Override public void onInputDeviceRemoved(int deviceId) { refreshControllerStatusIfVisible(); }
        @Override public void onInputDeviceChanged(int deviceId) { refreshControllerStatusIfVisible(); }
    };
    private boolean networkProbeInProgress;
    private volatile boolean deviceCodePolling;
    private volatile boolean tokenRefreshAttempted;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        if (state != null) selectedDestination = state.getInt("destination", 0);
        CatalogSnapshotStore store = new SharedPreferencesCatalogSnapshotStore(
            getSharedPreferences("kadris_catalog", MODE_PRIVATE));
        catalogSyncManager = new CatalogSyncManager(
            new ExperimentalXboxCloudCatalogProvider("NL", "nl-NL"),
            store, 6L * 60L * 60L * 1000L);
        catalogSnapshot = catalogSyncManager.current(System.currentTimeMillis());
        buildApplication();
        InputManager inputManager = (InputManager) getSystemService(INPUT_SERVICE);
        if (inputManager != null) inputManager.registerInputDeviceListener(inputDeviceListener, null);
        refreshCatalogInBackground();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        boolean handled = super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN && selectedDestination == 6
                && inputEventFeedback != null) {
            InputDevice device = InputDevice.getDevice(event.getDeviceId());
            String deviceName = device == null ? null : device.getName();
            boolean gamepad = device != null && (device.supportsSource(InputDevice.SOURCE_GAMEPAD)
                || device.supportsSource(InputDevice.SOURCE_JOYSTICK));
            String inputSummary = InputEventSummary.describe(
                KeyEvent.keyCodeToString(event.getKeyCode()), deviceName, gamepad);
            String mappedAction = nl.kadris.cloud.device.ControllerInputMapper.describe(event.getKeyCode());
            inputEventFeedback.setText(inputSummary + " • Actie: " + mappedAction);
        }
        return handled;
    }

    @Override public boolean onGenericMotionEvent(MotionEvent event) {
        if (selectedDestination == 6 && analogInputFeedback != null
                && event.getAction() == MotionEvent.ACTION_MOVE) {
            InputDevice device = event.getDevice();
            if (device != null && (event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                    || event.isFromSource(InputDevice.SOURCE_GAMEPAD))) {
                int source = event.getSource();
                InputDevice.MotionRange leftRange = device.getMotionRange(MotionEvent.AXIS_X, source);
                InputDevice.MotionRange leftYRange = device.getMotionRange(MotionEvent.AXIS_Y, source);
                InputDevice.MotionRange rightRange = device.getMotionRange(MotionEvent.AXIS_Z, source);
                InputDevice.MotionRange rightYRange = device.getMotionRange(MotionEvent.AXIS_RZ, source);
                InputDevice.MotionRange hatXRange = device.getMotionRange(MotionEvent.AXIS_HAT_X, source);
                InputDevice.MotionRange hatYRange = device.getMotionRange(MotionEvent.AXIS_HAT_Y, source);
                boolean hasLeftStick = leftRange != null && leftYRange != null;
                boolean hasRightStick = rightRange != null && rightYRange != null;
                boolean hasLeftTrigger = device.getMotionRange(MotionEvent.AXIS_LTRIGGER, source) != null
                    || device.getMotionRange(MotionEvent.AXIS_BRAKE, source) != null;
                boolean hasRightTrigger = device.getMotionRange(MotionEvent.AXIS_RTRIGGER, source) != null
                    || device.getMotionRange(MotionEvent.AXIS_GAS, source) != null;
                boolean hasHat = hatXRange != null || hatYRange != null;
                float leftFlat = leftRange == null ? 0.15f : leftRange.getFlat();
                float rightFlat = rightRange == null ? 0.15f : rightRange.getFlat();
                analogInputFeedback.setText(nl.kadris.cloud.device.AnalogInputSummary.describe(
                    device.getName(),
                    event.getAxisValue(MotionEvent.AXIS_X),
                    event.getAxisValue(MotionEvent.AXIS_Y),
                    event.getAxisValue(MotionEvent.AXIS_Z),
                    event.getAxisValue(MotionEvent.AXIS_RZ),
                    Math.max(event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                        event.getAxisValue(MotionEvent.AXIS_BRAKE)),
                    Math.max(event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                        event.getAxisValue(MotionEvent.AXIS_GAS)),
                    hasLeftStick, hasRightStick, hasLeftTrigger, hasRightTrigger,
                    leftFlat, rightFlat,
                    event.getAxisValue(MotionEvent.AXIS_HAT_X),
                    event.getAxisValue(MotionEvent.AXIS_HAT_Y), hasHat));
                // Diagnostics observe input; they must not consume events needed by Android
                // compatibility layers or another focused gameplay surface.
                return super.onGenericMotionEvent(event);
            }
        }
        return super.onGenericMotionEvent(event);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleMicrosoftCallback(intent);
    }

    @Override protected void onDestroy() {
        catalogExecutor.shutdownNow();
        deviceCodePolling = false;
        authExecutor.shutdownNow();
        diagnosticsExecutor.shutdownNow();
        InputManager inputManager = (InputManager) getSystemService(INPUT_SERVICE);
        if (inputManager != null) inputManager.unregisterInputDeviceListener(inputDeviceListener);
        super.onDestroy();
    }

    private void refreshCatalogInBackground() {
        catalogExecutor.execute(() -> {
            CatalogSnapshot refreshed = catalogSyncManager.refresh(System.currentTimeMillis());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                catalogSnapshot = refreshed;
                if (selectedDestination == 1 || selectedDestination == 2 || selectedDestination == 3) renderPage();
            });
        });
    }

    private void refreshCatalogManually() {
        if (catalogRefreshInProgress) return;
        catalogRefreshInProgress = true;
        renderPage();
        catalogExecutor.execute(() -> {
            CatalogSnapshot refreshed = catalogSyncManager.refresh(System.currentTimeMillis());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                catalogSnapshot = refreshed;
                catalogRefreshInProgress = false;
                renderPage();
                String message = refreshed.getState() == CatalogSnapshot.State.READY
                    ? refreshed.getGames().size() + " games bijgewerkt."
                    : refreshed.getState() == CatalogSnapshot.State.STALE
                        ? "Bron niet bereikbaar. Eerder opgehaalde catalogus blijft beschikbaar."
                        : "Catalogus kon niet worden opgehaald. Probeer het later opnieuw.";
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            });
        });
    }

    private void addCatalogRefreshControl() {
        Button refresh = actionButton(catalogRefreshInProgress
            ? "CATALOGUS VERNIEUWEN…" : "CATALOGUS VERNIEUWEN");
        refresh.setEnabled(!catalogRefreshInProgress);
        refresh.setAlpha(catalogRefreshInProgress ? 0.55f : 1f);
        refresh.setOnClickListener(v -> refreshCatalogManually());
        content.addView(refresh, top(12));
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
                focusSelectedNavigationItem();
            });
            item.setOnFocusChangeListener((v, focused) ->
                item.setBackground(navBackground(destination == selectedDestination, focused)));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(46));
            p.setMargins(0, 0, dp(8), 0);
            navigation.addView(item, p);
        }
    }

    private void focusSelectedNavigationItem() {
        navigation.post(() -> {
            View selected = navigation.getChildAt(selectedDestination);
            if (selected != null) selected.requestFocus();
        });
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
        hero.addView(text("TIP VOOR JE CONTROLLER", 11, PURPLE, true), top(14));
        hero.addView(text("Verbind je Bluetooth- of USB-controller eerst met je tv. Daarna opent Kadris de officiële Xbox-route. De Xbox-app of ondersteunde browser verwerkt de gameplay-invoer; Kadris stuurt zelf geen knoppen naar de stream.", 13, MUTED, false), top(5));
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
        SecureTokenStore accountStore = new SecureTokenStore(this);
        String microsoftStatus = accountStore.hasTokens() ? "Microsoft-token: lokaal opgeslagen"
            : "Microsoft-account: niet gekoppeld";
        String xboxStatus = accountStore.hasXboxIdentity() ? "Xbox-tokens: lokaal opgeslagen (niet live gevalideerd)"
            : "Xbox-identiteit: niet bevestigd";
        content.addView(text(microsoftStatus + " • " + xboxStatus, 14, WHITE, false), top(8));
        CatalogSnapshot snapshot = catalogSnapshot;
        String catalogStatus = snapshot == null ? "Onbekend"
            : catalogStateLabel(snapshot.getState());
        int gameCount = snapshot == null ? 0 : snapshot.getGames().size();
        content.addView(text("Abonnement: onbekend  •  Catalogus: " + catalogStatus,
            13, MUTED, false), top(5));
        content.addView(text("Catalogus: " + gameCount + " game(s) • Laatste controle: "
            + (snapshot == null ? "Onbekend" : formatCatalogTimestamp(snapshot.getFetchedAtEpochMillis())),
            12, MUTED, false), top(4));
    }

    private void renderDiscover() {
        pageHeading("Ontdekken", "Zoek in de automatisch bijgewerkte cloudgamecatalogus.");
        addCatalogRefreshControl();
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

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(filters, top(10));
        availabilityFilterButton = filterButton(AVAILABILITY_FILTERS[availabilityFilterIndex]);
        availabilityFilterButton.setOnClickListener(v -> {
            availabilityFilterIndex = (availabilityFilterIndex + 1) % AVAILABILITY_FILTERS.length;
            availabilityFilterButton.setText(AVAILABILITY_FILTERS[availabilityFilterIndex]);
            renderCatalogResults(search.getText().toString(), results);
        });
        platformFilterButton = filterButton(PLATFORM_FILTERS[platformFilterIndex]);
        platformFilterButton.setOnClickListener(v -> {
            platformFilterIndex = (platformFilterIndex + 1) % PLATFORM_FILTERS.length;
            platformFilterButton.setText(PLATFORM_FILTERS[platformFilterIndex]);
            renderCatalogResults(search.getText().toString(), results);
        });
        filters.addView(availabilityFilterButton, new LinearLayout.LayoutParams(0, dp(46), 1f));
        LinearLayout.LayoutParams platformParams = new LinearLayout.LayoutParams(0, dp(46), 1f);
        platformParams.leftMargin = dp(8);
        filters.addView(platformFilterButton, platformParams);
        Button sortButton = actionButton(catalogSortDescending ? "SORTERING: Z–A" : "SORTERING: A–Z");
        sortButton.setOnClickListener(v -> {
            catalogSortDescending = !catalogSortDescending;
            sortButton.setText(catalogSortDescending ? "SORTERING: Z–A" : "SORTERING: A–Z");
            renderCatalogResults(search.getText().toString(), results);
        });
        content.addView(sortButton, top(8));

        content.addView(results, top(12));
        renderCatalogResults("", results);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderCatalogResults(s == null ? "" : s.toString(), results);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        infoCard("BESCHIKBAARHEID ≠ ACCOUNTRECHT", "Status wordt niet geraden", "De experimentele feed toont welke titels in de catalogus voorkomen, maar bevestigt geen actuele speelbeschikbaarheid of persoonlijk accountrecht. Daarom blijven die statussen Onbekend totdat een betrouwbare, toegestane bron ze bevestigt.");
    }

    private void renderCatalogResults(String query, LinearLayout results) {
        results.removeAllViews();
        CatalogSnapshot snapshot = catalogSnapshot != null ? catalogSnapshot
            : catalogSyncManager.current(System.currentTimeMillis());
        CloudAvailability availability = null;
        if (availabilityFilterIndex == 1) availability = CloudAvailability.AVAILABLE;
        else if (availabilityFilterIndex == 2) availability = CloudAvailability.UNAVAILABLE;
        else if (availabilityFilterIndex == 3) availability = CloudAvailability.UNKNOWN;
        String platform = platformFilterIndex == 0 ? "" : PLATFORM_FILTERS[platformFilterIndex];
        java.util.List<Game> matches = GameCatalog.sortByTitle(
            GameCatalog.filter(snapshot.getGames(), query, availability, platform), catalogSortDescending);
        if (snapshot.getState() != CatalogSnapshot.State.READY) {
            String title = snapshot.getState() == CatalogSnapshot.State.SOURCE_UNAVAILABLE
                ? "Geen goedgekeurde gegevensbron"
                : "Catalogus nog niet gevuld";
            infoCardIn(results, "CATALOGUSSTATUS", title,
                "Status: " + catalogStateLabel(snapshot.getState()) + ". Bron: " + snapshot.getSourceName()
                + ". Laatst bijgewerkt: " + formatCatalogTimestamp(snapshot.getFetchedAtEpochMillis())
                + ". De experimentele Xbox-feed is niet bereikbaar of leverde geen bruikbare gegevens. De laatst opgeslagen catalogus blijft beschikbaar als die bestaat." );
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

    private TextView filterButton(String label) {
        TextView button = text(label, 12, WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), dp(8), dp(8), dp(8));
        button.setMinimumHeight(dp(48));
        button.setContentDescription(label);
        button.setFocusable(true);
        button.setClickable(true);
        button.setBackground(rounded(PANEL, Color.rgb(75, 62, 125), 10));
        button.setOnFocusChangeListener((v, focused) ->
            button.setBackground(rounded(focused ? PANEL_FOCUS : PANEL,
                focused ? PURPLE : Color.rgb(75, 62, 125), 10)));
        return button;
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

    private String catalogAvailabilityLabel(CloudAvailability availability) {
        if (availability == CloudAvailability.AVAILABLE) return "Opgenomen (accountrecht onbekend)";
        if (availability == CloudAvailability.UNAVAILABLE) return "Niet opgenomen";
        return "Onbekend";
    }

    private String catalogStateLabel(CatalogSnapshot.State state) {
        switch (state) {
            case READY: return "Actueel";
            case EMPTY: return "Bron gaf geen games terug";
            case STALE: return "Verouderde cache";
            case SOURCE_UNAVAILABLE: return "Bron niet beschikbaar";
            default: return "Onbekend";
        }
    }

    private String formatCatalogTimestamp(long timestamp) {
        if (timestamp <= 0L) return "Nog nooit";
        return new SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
            .format(new Date(timestamp));
    }

    private void renderLibrary() {
        pageHeading("Bibliotheek", "Je games uit de automatisch bijgewerkte catalogus.");
        addCatalogRefreshControl();
        if (catalogSnapshot == null || catalogSnapshot.getGames().isEmpty()) {
            infoCard("MIJN GAMES", "Nog geen catalogus geladen",
                "De experimentele Xbox-cloudcatalogus wordt automatisch opgehaald. Je hoeft op de tv geen bestanden te importeren.");
            return;
        }
        java.util.List<Game> games = catalogSnapshot.getGames();
        infoCard("CATALOGUS", games.size() + " game(s)", "Bron: " + catalogSnapshot.getSourceName()
            + ". Status: " + catalogStateLabel(catalogSnapshot.getState())
            + ". Laatst bijgewerkt: " + formatCatalogTimestamp(catalogSnapshot.getFetchedAtEpochMillis()) + ".");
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
        if (catalogSnapshot == null || catalogSnapshot.getGames().isEmpty()) {
            infoCard("OPGESLAGEN", favorites.size() + " game-ID(s)",
                "Je favorieten zijn lokaal bewaard. Zodra de automatische catalogus beschikbaar is, worden de titels weer gekoppeld.");
            return;
        }
        java.util.List<Game> savedGames = new java.util.ArrayList<>();
        for (Game game : catalogSnapshot.getGames()) {
            if (favorites.contains(game.getId())) savedGames.add(game);
        }
        infoCard("OPGESLAGEN", savedGames.size() + " game(s) in deze catalogus",
            "Favorieten worden lokaal op dit apparaat bewaard.");
        if (savedGames.isEmpty()) {
            infoCard("CATALOGUS", "Geen overeenkomende titels",
                "De opgeslagen favorieten-ID's staan niet in de huidige catalogus.");
            return;
        }
        for (Game game : savedGames) addGameCard(content, game, () -> renderPage());
    }

    private void addGameCard(LinearLayout parent, Game game, Runnable refresh) {
        LinearLayout card = panel();
        card.setPadding(dp(18), dp(15), dp(18), dp(15));
        card.addView(text(game.getGenre().isEmpty() ? "GENRE ONBEKEND" : game.getGenre(), 11, PURPLE, true));
        card.addView(text(game.getTitle(), 19, WHITE, true), top(6));
        card.addView(text("Cloudcatalogus: " + catalogAvailabilityLabel(game.getAvailability()), 13, MUTED, false), top(5));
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
        Button launch = actionButton("OPEN XBOX CLOUD GAMING");
        launch.setOnClickListener(v -> openXboxCloudForGame(game));
        card.addView(launch, top(8));
        card.addView(text("De officiële Xbox-omgeving opent; kies daar deze titel. Een directe gamelink is niet door Microsoft als publieke route bevestigd.",
            12, MUTED, false), top(5));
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
        pageHeading("Account", "Koppel je Microsoft-account via de officiële Microsoft-aanmeldpagina.");
        SecureTokenStore store = new SecureTokenStore(this);
        boolean connected = store.hasTokens();
        OAuthTokenMetadata tokenMetadata = store.readMetadata();
        boolean tokenExpired = tokenMetadata != null && tokenMetadata.isExpired(System.currentTimeMillis());
        infoCard("MICROSOFT-IDENTITEIT", connected
                ? tokenExpired ? "Opgeslagen token verlopen" : "Microsoft-token opgeslagen"
                : "Nog niet gekoppeld",
            connected ? "Er staat een Microsoft OAuth-token lokaal versleuteld opgeslagen. Dit bewijst niet dat de Xbox- of streamtoegang werkt."
                : "De tv toont een tijdelijke code. Rond de aanmelding af op je telefoon via Microsoft.");
        boolean xboxIdentityConnected = store.hasXboxIdentity();
        String gamertag = store.readXboxGamertag();
        infoCard("XBOX-IDENTITEIT", xboxIdentityConnected
                ? (gamertag.isEmpty() ? "Xbox User + XSTS-token verkregen" : "Gamertag: " + gamertag)
                : connected ? "Xbox-uitwisseling nog niet bevestigd" : "Niet gekoppeld",
            xboxIdentityConnected
                ? "Xbox User- en XSTS-tokens zijn lokaal opgeslagen. De tokens zijn niet op geldigheid, vervaldatum of daadwerkelijke cloudtoegang getest."
                : "De Xbox User Token- en XSTS-uitwisseling moet nog slagen.");
        boolean cloudXstsReady = store.hasExperimentalCloudXstsToken();
        infoCard("XCLOUD-AUTORISATIE (EXPERIMENTEEL)", cloudXstsReady
                ? "GSSV XSTS-token opgeslagen"
                : "Nog niet bevestigd",
            "Een opgeslagen experimenteel GSSV-token is niet live gevalideerd. Deze stap is niet officieel gedocumenteerd en bewijst geen streamtoegang of Game Pass-rechten.");
        if (!connected) {
            Button signIn = actionButton("AANMELDEN VIA TELEFOON");
            signIn.setOnClickListener(v -> beginMicrosoftSignIn());
            content.addView(signIn, top(14));
        } else {
            Button signOut = actionButton("AFMELDEN OP DIT APPARAAT");
            signOut.setOnClickListener(v -> { store.clear(); renderPage(); });
            content.addView(signOut, top(14));
        }
        String metadataStatus = tokenMetadata == null ? "Tokenvervaldatum/scope niet beschikbaar (oude of onvolledige tokenopslag)."
            : "Vervalt: " + new SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
                .format(new Date(tokenMetadata.getExpiresAtEpochMillis()))
                + " • Scope: " + (tokenMetadata.getScope().isEmpty() ? "niet teruggegeven" : tokenMetadata.getScope());
        accountFeedback = text(BuildConfig.MICROSOFT_CLIENT_ID.isEmpty()
            ? "Nog nodig: de eigen Microsoft Client ID van Kadris Cloud."
            : connected ? metadataStatus
            : "Klaar om Microsoft Device Code-aanmelding te starten.", 13, MUTED, false);
        content.addView(accountFeedback, top(10));
        if (connected && !BuildConfig.MICROSOFT_CLIENT_ID.isEmpty()
                && tokenMetadata != null
                && tokenMetadata.expiresSoon(System.currentTimeMillis(), TimeUnit.MINUTES.toMillis(5))
                && !tokenRefreshAttempted) {
            refreshMicrosoftTokenInBackground(store, tokenMetadata);
        }
        infoCard("ABONNEMENT", "Status onbekend",
            "Een Microsoft-login bewijst niet automatisch dat je Game Pass- of cloudrechten hebt. Die blijven onbekend totdat een toegestane bron ze bevestigt.");
    }

    private void refreshMicrosoftTokenInBackground(SecureTokenStore store, OAuthTokenMetadata metadata) {
        tokenRefreshAttempted = true;
        if (accountFeedback != null) accountFeedback.setText("Microsoft-token verloopt bijna; veilige vernieuwing wordt geprobeerd…");
        authExecutor.execute(() -> {
            try {
                String refreshToken = store.readRefreshToken();
                if (refreshToken.isEmpty()) throw new IllegalStateException("Geen refresh token beschikbaar");
                MicrosoftDeviceCodeClient client = new MicrosoftDeviceCodeClient(BuildConfig.MICROSOFT_CLIENT_ID);
                MicrosoftDeviceCodeClient.TokenResult refreshed =
                    client.refreshAccessToken(refreshToken, metadata.getScope());
                if (!refreshed.isSuccessful()) {
                    throw new IllegalStateException("Microsoft refresh geweigerd: " + refreshed.getError());
                }
                String rotatedRefreshToken = refreshed.getRefreshToken().isEmpty()
                    ? refreshToken : refreshed.getRefreshToken();
                String scope = refreshed.getScope().isEmpty() ? metadata.getScope() : refreshed.getScope();
                if (refreshed.getExpiresInSeconds() <= 0L) {
                    throw new IllegalStateException("Microsoft gaf geen geldige tokenvervalduur terug");
                }
                store.save(refreshed.getAccessToken(), rotatedRefreshToken,
                    refreshed.getTokenType(), scope, System.currentTimeMillis(),
                    refreshed.getExpiresInSeconds());
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    renderPage();
                    Toast.makeText(this, "Microsoft-token veilig vernieuwd.", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception exception) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (accountFeedback != null) accountFeedback.setText(
                        "Token vernieuwen lukte niet. Meld opnieuw aan via Microsoft; Xbox Cloud-toegang blijft onbevestigd.");
                });
            }
        });
    }

    private void beginMicrosoftSignIn() {
        String clientId = BuildConfig.MICROSOFT_CLIENT_ID;
        if (clientId == null || clientId.trim().isEmpty()) {
            if (accountFeedback != null) accountFeedback.setText(
                "Aanmelden niet gestart: registreer eerst Kadris Cloud als Microsoft public client en stel de Client ID in.");
            Toast.makeText(this, "Eigen Microsoft Client ID ontbreekt nog.", Toast.LENGTH_LONG).show();
            return;
        }
        if (deviceCodePolling) return;
        deviceCodePolling = true;
        if (accountFeedback != null) accountFeedback.setText("Microsoft vraagt een tijdelijke aanmeldcode aan…");
        authExecutor.execute(() -> {
            try {
                MicrosoftDeviceCodeClient client = new MicrosoftDeviceCodeClient(clientId);
                MicrosoftDeviceCodeClient.DeviceCode code = client.requestDeviceCode();
                runOnUiThread(() -> showDeviceCode(code));
                long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(code.getExpiresInSeconds());
                long interval = code.getIntervalSeconds();
                while (deviceCodePolling && System.currentTimeMillis() < deadline) {
                    Thread.sleep(TimeUnit.SECONDS.toMillis(interval));
                    if (!deviceCodePolling) return;
                    MicrosoftDeviceCodeClient.TokenResult result = client.pollToken(code);
                    if (result.isSuccessful()) {
                        SecureTokenStore tokenStore = new SecureTokenStore(getApplicationContext());
                        tokenStore.save(result.getAccessToken(), result.getRefreshToken(),
                            result.getTokenType(), result.getScope(),
                            System.currentTimeMillis(), result.getExpiresInSeconds());
                        tokenStore.clearXboxIdentity();
                        boolean xboxIdentityReady = false;
                        String xboxIdentityMessage = "Microsoft-login gelukt; Xbox-identiteit kon nog niet worden bevestigd.";
                        try {
                            XboxIdentityClient.IdentityResult xbox =
                                new XboxIdentityClient().authenticate(result.getAccessToken());
                            tokenStore.saveXboxIdentity(xbox.getUserToken(), xbox.getXstsToken(),
                                xbox.getUserHash(), xbox.getGamertag(), xbox.getXuid());
                            xboxIdentityReady = true;
                            xboxIdentityMessage = "Xbox-identiteit bevestigd. Extra xCloud-autorisatie wordt experimenteel getest.";
                            try {
                                // Never leave an old token looking like a fresh authorization result.
                                tokenStore.clearExperimentalCloudXstsToken();
                                String cloudXsts = new XboxIdentityClient()
                                    .requestExperimentalCloudXsts(xbox.getUserToken());
                                tokenStore.saveExperimentalCloudXstsToken(cloudXsts);
                                xboxIdentityMessage = "Xbox-identiteit en experimentele GSSV-autorisatie verkregen; streamtoegang nog niet bevestigd.";
                            } catch (Exception cloudAuthError) {
                                // Keep ordinary Xbox identity; GSSV authorization remains explicitly unconfirmed.
                            }
                        } catch (Exception xboxError) {
                            // Keep Microsoft identity, but never mislabel the Xbox account as linked.
                        }
                        final boolean xboxReadyForUi = xboxIdentityReady;
                        final String xboxMessageForUi = xboxIdentityMessage;
                        deviceCodePolling = false;
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            renderPage();
                            if (accountFeedback != null) accountFeedback.setText(xboxMessageForUi);
                            Toast.makeText(this, xboxReadyForUi
                                ? "Microsoft en Xbox-identiteit gekoppeld."
                                : "Microsoft-login gelukt; Xbox-koppeling nog niet bevestigd.",
                                Toast.LENGTH_LONG).show();
                        });
                        return;
                    }
                    if (result.isAuthorizationPending()) continue;
                    if (result.isSlowDown()) { interval += 5L; continue; }
                    finishDeviceCodeFlow(result.isExpired()
                        ? "De Microsoft-aanmeldcode is verlopen. Start opnieuw."
                        : result.isDeclined() ? "De Microsoft-aanmelding is geweigerd of geannuleerd."
                        : "Microsoft-aanmelding mislukt: " + result.getError());
                    return;
                }
                if (deviceCodePolling) finishDeviceCodeFlow("De Microsoft-aanmeldcode is verlopen. Start opnieuw.");
            } catch (Exception exception) {
                finishDeviceCodeFlow("Microsoft-aanmelding kon niet worden voltooid. Controleer Client ID en appregistratie.");
            }
        });
    }

    private void showDeviceCode(MicrosoftDeviceCodeClient.DeviceCode code) {
        if (isFinishing() || isDestroyed()) return;
        if (selectedDestination != 5) { selectedDestination = 5; renderNavigation(); }
        content.removeAllViews();
        pageHeading("Microsoft aanmelden", "Voltooi de aanmelding op je telefoon.");
        infoCard("1 • OPEN OP JE TELEFOON", code.getVerificationUri(),
            "Open deze Microsoft-verificatiepagina op je telefoon of computer.");
        LinearLayout codePanel = panel();
        codePanel.setPadding(dp(24), dp(24), dp(24), dp(24));
        codePanel.addView(text("JOUW TIJDELIJKE CODE", 12, PURPLE, true));
        TextView codeValue = text(code.getUserCode(), 34, WHITE, true);
        codeValue.setGravity(Gravity.CENTER);
        codePanel.addView(codeValue, top(10));
        content.addView(codePanel, top(14));
        Button open = actionButton("OPEN MICROSOFT-AANMELDPAGINA");
        open.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(code.getVerificationUri()))));
        content.addView(open, top(14));
        accountFeedback = text("Wacht op bevestiging door Microsoft… Laat Kadris Cloud openstaan op de tv.",
            14, MUTED, false);
        content.addView(accountFeedback, top(12));
        Button cancel = actionButton("ANNULEREN");
        cancel.setOnClickListener(v -> { deviceCodePolling = false; renderPage(); });
        content.addView(cancel, top(12));
        codeValue.setFocusable(true);
        codeValue.requestFocus();
    }

    private void finishDeviceCodeFlow(String message) {
        deviceCodePolling = false;
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (selectedDestination != 5) { selectedDestination = 5; renderNavigation(); }
            renderPage();
            if (accountFeedback != null) accountFeedback.setText(message);
        });
    }

    private void handleMicrosoftCallback(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri callback = intent.getData();
        if (!"kadriscloud".equals(callback.getScheme())
            || !"oauth".equals(callback.getHost())
            || !"/callback".equals(callback.getPath())) return;
        String code = OAuthCallbackValidator.authorizationCode(callback.toString(),
            "kadriscloud://oauth/callback", pendingOAuthState);
        boolean hasVerifier = pendingPkceVerifier != null;
        pendingOAuthState = null;
        pendingPkceVerifier = null;
        if (code != null && hasVerifier) {
            Toast.makeText(this,
                "Microsoft-callback gecontroleerd. Tokenuitwisseling is nog niet ingeschakeld.",
                Toast.LENGTH_LONG).show();
            if (selectedDestination != 5) {
                selectedDestination = 5;
                renderNavigation();
                renderPage();
            }
            if (accountFeedback != null) accountFeedback.setText(
                "Callback en state gecontroleerd. Je account is nog niet gekoppeld: tokenuitwisseling en Xbox-autorisatie moeten nog worden afgerond.");
        } else {
            Toast.makeText(this, "Microsoft-aanmelding geannuleerd of callback ongeldig.", Toast.LENGTH_LONG).show();
            if (accountFeedback != null) accountFeedback.setText(
                "Aanmelding niet voltooid. De callback kwam niet overeen met de verwachte beveiligde aanmeldsessie.");
        }
    }

    private void renderSettings() {
        pageHeading("Instellingen", "Voorkeuren en apparaatinformatie.");
        infoCard("APP-VERSIE", "Kadris Cloud 0.1.0", "Vroege ontwikkelversie. Nog niet geschikt als release.");
        UiModeManager uiMode = (UiModeManager) getSystemService(UI_MODE_SERVICE);
        boolean televisionMode = uiMode != null
            && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION;
        boolean leanbackFeature = getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK);
        DeviceProfile profile = DeviceProfile.create(televisionMode, leanbackFeature,
            android.os.Build.MANUFACTURER, android.os.Build.MODEL, android.os.Build.VERSION.SDK_INT);
        infoCard("APPARAATDETECTIE", profile.getFormFactor(), profile.getSummary());
        infoCard("COMPATIBILITEIT", "Nog niet model-gevalideerd",
            "Deze detectie herkent Android TV, maar bevestigt niet dat Xbox Cloud Gaming op dit specifieke tv-model, deze firmware of browser werkt.");
        controllerStatusFeedback = text("", 14, MUTED, false);
        content.addView(controllerStatusFeedback, top(10));
        updateControllerStatus();
        inputEventFeedback = text("Druk op een knop om de ontvangen invoer en het apparaat te controleren.", 13, MUTED, false);
        content.addView(inputEventFeedback, top(8));
        infoCard("INVOERTEST", "Live knopdiagnostiek",
            "Druk op een toets van de afstandsbediening of controller terwijl dit scherm open is. De laatst ontvangen knop wordt hier getoond.");
        analogInputFeedback = text("Beweeg een analoge stick of druk op een trigger om live waarden te zien.",
            13, MUTED, false);
        content.addView(analogInputFeedback, top(8));
        infoCard("ANALOGE INVOER", "Stick- en triggerdiagnostiek",
            "Toont de X/Y-beweging van sticks en de waarden van triggers wanneer een aangesloten controller analoge invoer doorgeeft.");

        String[] network = readNetworkStatus();
        infoCard("NETWERKDIAGNOSTIEK", network[0], network[1]);
        Button probeButton = actionButton(networkProbeInProgress
            ? "VERBINDING TESTEN…" : "TEST XBOX-WEBVERBINDING");
        probeButton.setEnabled(!networkProbeInProgress);
        probeButton.setOnClickListener(v -> runXboxEndpointProbe());
        content.addView(probeButton, top(10));
        networkProbeFeedback = text("Nog geen HTTPS-test uitgevoerd.", 13, MUTED, false);
        content.addView(networkProbeFeedback, top(8));
        infoCard("DIAGNOSTIEKDETAIL", "Wat wordt gecontroleerd?",
            "De test meet de tijd voor een HTTPS-verzoek naar xbox.com/play en of de server reageert. Dit is geen pingtest, packet-lossmeting, bandbreedtetest of garantie voor een stabiele cloudstream.");
    }

    private void refreshControllerStatusIfVisible() {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed() && selectedDestination == 6
                    && controllerStatusFeedback != null) updateControllerStatus();
        });
    }

    private void updateControllerStatus() {
        int connectedGamepads = 0;
        int connectedDpads = 0;
        int physicalDevices = 0;
        StringBuilder deviceDetails = new StringBuilder();
        for (int deviceId : InputDevice.getDeviceIds()) {
            InputDevice input = InputDevice.getDevice(deviceId);
            if (input == null || input.isVirtual()) continue;
            physicalDevices++;
            boolean gamepad = input.supportsSource(InputDevice.SOURCE_GAMEPAD)
                || input.supportsSource(InputDevice.SOURCE_JOYSTICK);
            boolean dpad = input.supportsSource(InputDevice.SOURCE_DPAD);
            if (gamepad) connectedGamepads++;
            if (dpad && !gamepad) connectedDpads++;

            if (deviceDetails.length() > 0) deviceDetails.append("\\n\\n");
            deviceDetails.append(input.getName());
            deviceDetails.append(gamepad ? " • GAMEPAD" : dpad ? " • D-PAD" : " • INVOERAPPARAAT");
            deviceDetails.append("\\nBronnen:");
            if (input.supportsSource(InputDevice.SOURCE_GAMEPAD)) deviceDetails.append(" gamepad");
            if (input.supportsSource(InputDevice.SOURCE_JOYSTICK)) deviceDetails.append(" joystick");
            if (dpad) deviceDetails.append(" D-pad");
            if (input.supportsSource(InputDevice.SOURCE_KEYBOARD)) deviceDetails.append(" toetsenbord");
            if (input.supportsSource(InputDevice.SOURCE_MOUSE)) deviceDetails.append(" muis");
            if (input.supportsSource(InputDevice.SOURCE_TOUCHSCREEN)) deviceDetails.append(" touchscreen");
            deviceDetails.append("\\nVendor/product: ")
                .append(String.format(Locale.ROOT, "%04X/%04X", input.getVendorId(), input.getProductId()));
            if (!input.getMotionRanges().isEmpty()) {
                deviceDetails.append("\\nAnaloge assen:");
                for (InputDevice.MotionRange range : input.getMotionRanges()) {
                    deviceDetails.append(" ").append(MotionEvent.axisToString(range.getAxis()));
                }
            }
        }
        boolean gamepadFeature = getPackageManager().hasSystemFeature(PackageManager.FEATURE_GAMEPAD);
        ControllerProfile controller = ControllerProfile.create(
            connectedGamepads, connectedDpads, gamepadFeature);
        StringBuilder status = new StringBuilder("BEDIENING • ")
            .append(controller.getStatus()).append("\\n")
            .append(controller.getSummary())
            .append("\\nFysieke invoerapparaten: ").append(physicalDevices)
            .append("\\nPlatform meldt gamepadfunctie: ").append(gamepadFeature ? "ja" : "nee");
        if (deviceDetails.length() == 0) {
            status.append("\\n\\nGeen fysieke invoerapparaten gevonden. Verbind een controller via Bluetooth of USB.");
        } else {
            status.append("\\n\\nAPPARAATOVERZICHT\\n").append(deviceDetails);
        }
        status.append("\\n\\nApparaten worden automatisch bijgewerkt. Detectie bewijst niet dat een externe cloudgame de invoer ontvangt.");
        controllerStatusFeedback.setText(status.toString());
    }

    private void runXboxEndpointProbe() {
        if (networkProbeInProgress) return;
        networkProbeInProgress = true;
        renderPage();
        diagnosticsExecutor.execute(() -> {
            long started = System.nanoTime();
            NetworkProbeResult result;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL("https://www.xbox.com/play").openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(6000);
                connection.setReadTimeout(6000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "KadrisCloud-ConnectivityCheck/1.0");
                int status = connection.getResponseCode();
                long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
                result = NetworkProbeResult.success(status, elapsed);
            } catch (Exception error) {
                long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
                String detail = error instanceof java.net.SocketTimeoutException
                    ? "Time-out tijdens verbinden met Xbox."
                    : "HTTPS-verzoek mislukt: " + error.getClass().getSimpleName();
                result = NetworkProbeResult.failure(elapsed, detail);
            } finally {
                if (connection != null) connection.disconnect();
            }
            NetworkProbeResult completed = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                networkProbeInProgress = false;
                if (selectedDestination == 6) {
                    renderPage();
                    if (networkProbeFeedback != null) {
                        String message = completed.getStatusLabel() + " • "
                            + completed.getElapsedMillis() + " ms • HTTP "
                            + completed.getHttpStatus() + ". " + completed.getDetail();
                        networkProbeFeedback.setText(message);
                    }
                }
            });
        });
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
        card.setContentDescription(heading + ". " + detail);
        card.setMinimumHeight(dp(104));
        card.setOnClickListener(v -> {
            selectedDestination = destination;
            renderNavigation();
            renderPage();
            focusSelectedNavigationItem();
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
        b.setMinimumHeight(dp(48));
        b.setContentDescription(label);
        b.setBackground(rounded(PURPLE, PURPLE, 10));
        b.setFocusable(true);
        b.setOnFocusChangeListener((v, focused) ->
            b.setBackground(rounded(focused ? Color.rgb(160, 132, 255) : PURPLE, WHITE, 10)));
        return b;
    }

    private void openXboxCloudForGame(Game game) {
        if (game == null) return;
        Toast.makeText(this, "Xbox Cloud Gaming openen voor: " + game.getTitle(),
            Toast.LENGTH_SHORT).show();
        openXboxCloud();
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
