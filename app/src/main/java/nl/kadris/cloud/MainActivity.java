package nl.kadris.cloud;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(9, 12, 24);
    private static final int PANEL = Color.rgb(20, 26, 46);
    private static final int PURPLE = Color.rgb(130, 91, 255);
    private static final int MUTED = Color.rgb(160, 170, 195);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        setContentView(buildHome());
    }

    private View buildHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(42), dp(28), dp(42), dp(36));
        scroll.addView(page);

        TextView brand = text("KADRIS CLOUD", 14, PURPLE, true);
        page.addView(brand);
        TextView title = text("Jouw games. Eén plek.", 34, Color.WHITE, true);
        LinearLayout.LayoutParams titleParams = params(-1, -2);
        titleParams.topMargin = dp(12);
        page.addView(title, titleParams);
        TextView subtitle = text("Cloud gaming dashboard  •  Android TV preview", 16, MUTED, false);
        LinearLayout.LayoutParams subParams = params(-1, -2);
        subParams.topMargin = dp(8);
        page.addView(subtitle, subParams);

        LinearLayout hero = panel();
        LinearLayout.LayoutParams heroParams = params(-1, -2);
        heroParams.topMargin = dp(28);
        page.addView(hero, heroParams);
        hero.setPadding(dp(24), dp(22), dp(24), dp(22));
        hero.addView(text("KLAAR OM TE SPELEN?", 13, PURPLE, true));
        hero.addView(text("Xbox Cloud Gaming", 25, Color.WHITE, true), top(8));
        hero.addView(text("Open de officiële Xbox-cloudgamingpagina. Je Microsoft-account en eventuele abonnementen blijven bij Microsoft.", 15, MUTED, false), top(8));
        Button play = actionButton("OPEN XBOX CLOUD GAMING");
        hero.addView(play, top(18));
        play.setOnClickListener(v -> openXboxCloud());

        page.addView(text("JOUW BIBLIOTHEEK", 13, MUTED, true), top(30));
        page.addView(text("Je gameoverzicht verschijnt hier zodra een toegestane cataloguskoppeling beschikbaar is.", 17, Color.WHITE, true), top(10));

        LinearLayout cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(cards, top(16));
        cards.addView(gameCard("GAMEBIBLIOTHEEK", "Nog niet gekoppeld", "Catalogusstatus: niet beschikbaar"));
        cards.addView(gameCard("FAVORIETEN", "Jouw selectie", "Bewaar straks je favorieten"));
        cards.addView(gameCard("SESSIES", "Speelgeschiedenis", "Lokale Kadris-statistieken"));

        page.addView(text("APPSTATUS", 13, MUTED, true), top(28));
        page.addView(text("Xbox-account: niet gekoppeld", 15, Color.WHITE, false), top(10));
        page.addView(text("Abonnement: onbekend  •  Streaming: via officiële Xbox-route", 14, MUTED, false), top(6));
        page.addView(text("Preview 0.1.0 — geen stream- of accountkoppeling actief.", 13, MUTED, false), top(18));
        return scroll;
    }

    private View gameCard(String heading, String title, String detail) {
        LinearLayout card = panel();
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(150), 1f);
        p.setMargins(0, 0, dp(12), 0);
        card.addView(text(heading, 11, PURPLE, true));
        card.addView(text(title, 17, Color.WHITE, true), top(12));
        card.addView(text(detail, 12, MUTED, false), top(8));
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setOnFocusChangeListener((v, focused) -> card.setBackground(round(focused ? Color.rgb(44, 39, 78) : PANEL, focused ? PURPLE : Color.rgb(39, 47, 72), 14)));
        return card;
    }

    private Button actionButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setPadding(dp(18), dp(8), dp(18), dp(8));
        b.setBackground(round(PURPLE, PURPLE, 10));
        b.setFocusable(true);
        b.setOnFocusChangeListener((v, focused) -> b.setBackground(round(focused ? Color.rgb(159, 130, 255) : PURPLE, Color.WHITE, 10)));
        return b;
    }

    private void openXboxCloud() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.xbox.com/play"));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Xbox Cloud Gaming kan niet worden geopend op dit apparaat.", Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout panel() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(round(PANEL, Color.rgb(39, 47, 72), 14));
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

    private GradientDrawable round(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(margin);
        return p;
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
