package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/**
 * Drives the real screens off-device with scripted coins, checks what they show, and writes
 * PNGs to app/build/screenshots/.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h891dp-port-xxhdpi")
public class ScreensTest {
    private final Locale saved = Locale.getDefault();

    @Before
    public void setUp() {
        Locale.setDefault(Locale.US);
        CoinView.animationsEnabled = false;
        Application app = RuntimeEnvironment.getApplication();
        new File(app.getFilesDir(), "game.properties").delete();
        new File(app.getFilesDir(), "history.txt").delete();
        app.getSharedPreferences("ui", 0).edit().clear().commit();
        Store.reset();
        Store.coin = Coin.FAIR;
    }

    @After
    public void tearDown() {
        Locale.setDefault(saved);
        Store.coin = Coin.FAIR;
        CoinView.animationsEnabled = true;
    }

    private static <T extends Activity> T start(Class<T> c) {
        T a = Robolectric.buildActivity(c).setup().get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private static <T extends Activity> T start(Intent i, Class<T> c) {
        T a = Robolectric.buildActivity(c, i).setup().get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private static String text(Activity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private static void click(Activity a, int id) {
        assertTrue("not clickable", a.findViewById(id).isEnabled());
        a.findViewById(id).performClick();
        ShadowLooper.idleMainLooper();
    }

    private static boolean visible(Activity a, int id) {
        return a.findViewById(id).getVisibility() == View.VISIBLE;
    }

    private static Game game() {
        return Store.get(RuntimeEnvironment.getApplication()).game();
    }

    @Test
    public void homeStartsClean() throws Exception {
        MainActivity a = start(MainActivity.class);
        assertEquals("4/4", text(a, R.id.okaun_pt));
        assertEquals("Turn 1", text(a, R.id.turn_label));
        assertEquals("0", text(a, R.id.game_coins));
        assertEquals("—", text(a, R.id.game_chance));
        assertEquals("4", text(a, R.id.power_value));
        assertEquals("4", text(a, R.id.tough_value));
        assertEquals("OFF", text(a, R.id.thumb_state));
        assertFalse(a.findViewById(R.id.undo).isEnabled());
        assertFalse(text(a, R.id.about).contains("Sheep627"));
        render(a, "home-new");
    }

    @Test
    public void thumbToggleIsSharedAndSaved() {
        MainActivity a = start(MainActivity.class);
        click(a, R.id.thumb_toggle);
        assertEquals("ON", text(a, R.id.thumb_state));
        StreakActivity s = start(StreakActivity.class);
        assertEquals("ON", text(s, R.id.thumb_state));
        Store.reset();
        assertTrue(game().thumb);
    }

    @Test
    public void manualStreakThumbChoices() throws Exception {
        game().thumb = true;
        StreakActivity a = start(StreakActivity.class);
        click(a, R.id.mode_manual);
        assertEquals("Flip", text(a, R.id.flip));
        assertTrue(visible(a, R.id.coin2));

        // H + T: both choices.
        Store.coin = new Script("HT");
        click(a, R.id.flip);
        assertTrue(visible(a, R.id.choice_row));
        assertFalse(visible(a, R.id.flip));
        assertTrue(visible(a, R.id.choice_continue));
        assertTrue(visible(a, R.id.choice_stop));
        assertEquals("Heads + Tails", text(a, R.id.result));
        render(a, "streak-manual-choice");
        click(a, R.id.choice_continue);
        assertEquals("Kept heads · win!", text(a, R.id.result));
        assertEquals("Streak: 1 win", text(a, R.id.streak));
        assertEquals("Chance of 1 win in a row with Krark’s Thumb: 75.0% (1 in 1)",
                text(a, R.id.streak_chance));
        assertEquals(1f, ((View) a.findViewById(R.id.coin1)).getAlpha(), 0);
        assertEquals(0.3f, ((View) a.findViewById(R.id.coin2)).getAlpha(), 0.001);

        // H + H: continue only.
        Store.coin = new Script("HH");
        click(a, R.id.flip);
        assertTrue(visible(a, R.id.choice_continue));
        assertFalse(visible(a, R.id.choice_stop));
        click(a, R.id.choice_continue);

        // T + T: stop only.
        Store.coin = new Script("TT");
        click(a, R.id.flip);
        assertFalse(visible(a, R.id.choice_continue));
        assertTrue(visible(a, R.id.choice_stop));
        click(a, R.id.choice_stop);
        assertEquals("Streak ended at 2 wins", text(a, R.id.streak));
        assertEquals("Start a new streak", text(a, R.id.flip));
        assertEquals("Turn 1: 3 flips · 2 won · Okaun 16/16", text(a, R.id.turn_summary));
        render(a, "streak-manual-over");

        // Undo puts the last flip back.
        click(a, R.id.undo);
        assertEquals("Streak: 2 wins", text(a, R.id.streak));
        assertEquals(2, game().turn().flips());
    }

    @Test
    public void manualStreakNoThumbStopsOnTails() {
        StreakActivity a = start(StreakActivity.class);
        click(a, R.id.mode_manual);
        assertFalse(visible(a, R.id.coin2));
        Store.coin = new Script("HT");
        click(a, R.id.flip);
        assertFalse(visible(a, R.id.choice_row));
        assertEquals("Heads · win!", text(a, R.id.result));
        assertEquals("Chance of 1 win in a row: 50.0% (1 in 2)", text(a, R.id.streak_chance));
        click(a, R.id.flip);
        assertEquals("Tails · streak over", text(a, R.id.result));
        assertEquals(2, game().turn().flips());
        assertEquals(1, game().turn().wins());
    }

    @Test
    public void autoStreak() throws Exception {
        game().thumb = true;
        StreakActivity a = start(StreakActivity.class);
        assertTrue(a.findViewById(R.id.mode_auto).isSelected());
        Store.coin = new Script("HT HH TH HT TT");
        click(a, R.id.flip);
        assertEquals("4 wins in a row", text(a, R.id.streak));
        assertEquals("Chance of 4 wins in a row with Krark’s Thumb: 31.6% (1 in 3)",
                text(a, R.id.streak_chance)); // (3/4)^4
        assertEquals("HT  HH  TH  HT  TT", text(a, R.id.log));
        assertEquals("Tails + tails · lost", text(a, R.id.result));
        assertEquals("Turn 1: 5 flips · 4 won · Okaun 64/64", text(a, R.id.turn_summary));
        assertEquals("Undo 5 flips", text(a, R.id.undo));
        render(a, "streak-auto");
    }

    @Test
    public void autoStreakAnimatesAndSkips() {
        CoinView.animationsEnabled = true;
        StreakActivity a = start(StreakActivity.class);
        Store.coin = new Script("HHHHT");
        a.findViewById(R.id.flip).performClick(); // looper not idled: the first spin is running
        assertEquals(5, game().turn().flips()); // recorded at once, shown over time
        assertTrue(((CoinView) a.findViewById(R.id.coin1)).isSpinning());
        assertEquals("Skip", text(a, R.id.flip));
        assertFalse(a.findViewById(R.id.undo).isEnabled());
        a.findViewById(R.id.flip).performClick(); // skip to the end
        assertFalse(((CoinView) a.findViewById(R.id.coin1)).isSpinning());
        ShadowLooper.idleMainLooper();
        assertEquals("4 wins in a row", text(a, R.id.streak));
        assertEquals("Flip another streak", text(a, R.id.flip));
    }

    @Test
    public void flipNThumbChoices() throws Exception {
        game().thumb = true;
        FlipNActivity a = start(FlipNActivity.class);
        click(a, R.id.n3);
        assertEquals("Flip 3 times (6 coins)", text(a, R.id.flip));
        Store.coin = new Script("HH HT TT");
        click(a, R.id.flip);
        assertEquals(0, game().turn().flips()); // waiting for the HT choice
        ViewGroup rows = a.findViewById(R.id.results);
        assertEquals(3, rows.getChildCount());
        assertEquals(View.GONE, rows.getChildAt(0).findViewById(R.id.choice).getVisibility());
        assertEquals(View.VISIBLE, rows.getChildAt(1).findViewById(R.id.choice).getVisibility());
        assertEquals("Record: 2 of 3 won", text(a, R.id.flip));
        assertFalse(a.findViewById(R.id.n1).isEnabled());
        render(a, "flipn-choose");
        rows.getChildAt(1).findViewById(R.id.choose_loss).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals("Record: 1 of 3 won", text(a, R.id.flip));
        click(a, R.id.flip);
        assertEquals(3, game().turn().flips());
        assertEquals(1, game().turn().wins());
        assertEquals("1 of 3 won", text(a, R.id.summary));
        assertEquals("Flip 3 times (6 coins)", text(a, R.id.flip));
        render(a, "flipn-done");
    }

    @Test
    public void flipNNoThumb() {
        FlipNActivity a = start(FlipNActivity.class);
        click(a, R.id.n5);
        assertEquals("Flip 5 coins", text(a, R.id.flip));
        Store.coin = new Script("HTHHT");
        click(a, R.id.flip);
        assertEquals("3 of 5 won", text(a, R.id.summary));
        assertEquals(5, game().turn().flips());
    }

    @Test
    public void correctionAndOkaunAdjust() throws Exception {
        Store.coin = new Script("HHHT");
        game().autoStreak(Store.coin);
        MainActivity a = start(MainActivity.class);
        assertEquals("32/32", text(a, R.id.okaun_pt));

        click(a, R.id.edit_turn);
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        EditText flips = d.findViewById(R.id.value1), wins = d.findViewById(R.id.value2);
        assertEquals("4", flips.getText().toString());
        wins.setText("5");
        assertFalse(d.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
        assertEquals("Wins can't be more than flips",
                ((TextView) d.findViewById(R.id.error)).getText().toString());
        wins.setText("1");
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals("1", text(a, R.id.turn_wins));
        assertEquals("4", text(a, R.id.game_coins)); // game counts the coins actually flipped
        assertEquals("3", text(a, R.id.game_heads));
        assertEquals("8/8", text(a, R.id.okaun_pt)); // recalculated immediately

        click(a, R.id.doublings_plus);
        click(a, R.id.doublings_plus);
        assertEquals("32/32", text(a, R.id.okaun_pt));
        assertEquals("1", text(a, R.id.turn_wins)); // stats untouched

        // Base P/T: +/- steppers, or tap the number to type it.
        click(a, R.id.power_minus);
        assertEquals("3", text(a, R.id.power_value));
        assertEquals("24/32", text(a, R.id.okaun_pt));
        click(a, R.id.tough_plus);
        click(a, R.id.tough_plus);
        assertEquals("6", text(a, R.id.tough_value));
        assertEquals("24/48", text(a, R.id.okaun_pt));
        click(a, R.id.tough_value);
        d = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("6", ((EditText) d.findViewById(R.id.value2)).getText().toString());
        ((EditText) d.findViewById(R.id.value2)).setText("4");
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals("24/32", text(a, R.id.okaun_pt));
        assertEquals("Chance of 3 or more heads from 4 coins: 31.3%.", text(a, R.id.luck_text));
        assertEquals("31.3%", text(a, R.id.game_chance));
        render(a, "home-playing");

        click(a, R.id.new_turn);
        assertEquals("3/4", text(a, R.id.okaun_pt));
        assertEquals("Turn 2", text(a, R.id.turn_label));
        assertEquals("0", text(a, R.id.turn_flips));
        assertEquals("4", text(a, R.id.game_coins));

        // New turn is undone from the same Undo button.
        assertEquals("Undo new turn", text(a, R.id.undo));
        click(a, R.id.undo);
        assertEquals("Turn 1", text(a, R.id.turn_label));
        assertEquals("1", text(a, R.id.turn_wins));
        assertEquals("24/32", text(a, R.id.okaun_pt)); // the +2 doublings came back too
        assertEquals("Undo correction", text(a, R.id.undo));
    }

    @Test
    public void gameSurvivesRestart() {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        Store.coin = new Script("HHT");
        game().autoStreak(Store.coin);
        Store.get(RuntimeEnvironment.getApplication()).save();
        c.pause().stop().destroy();
        Store.reset(); // as if the process was killed
        MainActivity a = start(MainActivity.class);
        assertEquals("3", text(a, R.id.game_coins));
        assertEquals("16/16", text(a, R.id.okaun_pt));
        assertTrue(a.findViewById(R.id.undo).isEnabled());
    }

    @Test
    public void newGameHistoryDetailDelete() throws Exception {
        Store.coin = new Script("HHHT HT");
        game().autoStreak(Store.coin);
        game().newTurn();
        game().autoStreak(Store.coin);
        MainActivity a = start(MainActivity.class);
        click(a, R.id.new_game);
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals("0", text(a, R.id.game_coins));
        assertEquals("Turn 1", text(a, R.id.turn_label));

        Store.reset(); // history persists
        HistoryActivity h = start(HistoryActivity.class);
        ViewGroup list = h.findViewById(R.id.list);
        assertEquals(1, list.getChildCount());
        String line = ((TextView) list.getChildAt(0).findViewById(R.id.line)).getText().toString();
        assertEquals("6 flips · 4 heads · 67% · 34.4% this lucky", line); // P(≥4 of 6) = 22/64
        render(h, "history");

        list.getChildAt(0).performClick();
        Intent next = shadowOf(h).getNextStartedActivity();
        GameDetailActivity g = start(next, GameDetailActivity.class);
        assertEquals("6", text(g, R.id.flips));
        assertEquals("4", text(g, R.id.wins));
        assertEquals("34.4%", text(g, R.id.luck));
        assertEquals(2, ((ViewGroup) g.findViewById(R.id.turns)).getChildCount());
        render(g, "detail");
        click(g, R.id.delete);
        d = (AlertDialog) ShadowDialog.getLatestDialog();
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertTrue(g.isFinishing());
        Store.reset();
        assertTrue(Store.get(RuntimeEnvironment.getApplication()).history().games().isEmpty());
    }

    @Test
    public void emptyGameIsNotSaved() {
        MainActivity a = start(MainActivity.class);
        click(a, R.id.new_game);
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertTrue(Store.get(a).history().games().isEmpty());
    }

    @Test
    public void footerHasNoDesignCredit() throws Exception {
        MainActivity a = start(MainActivity.class);
        ScrollView sv = (ScrollView) ((ViewGroup) a.findViewById(R.id.about).getParent()).getParent();
        sv.fullScroll(View.FOCUS_DOWN);
        ShadowLooper.idleMainLooper();
        assertFalse(text(a, R.id.about).contains("Sheep627"));
        assertTrue(text(a, R.id.about).startsWith("Okaun Flips"));
        render(a, "home-footer");
    }

    @Test
    public void thumbCountsBothCoinsInGameStats() throws Exception {
        game().thumb = true;
        Store.coin = new Script("HT HH TT");
        game().autoStreak(Store.coin);
        MainActivity a = start(MainActivity.class);
        assertEquals("6", text(a, R.id.game_coins));
        assertEquals("3", text(a, R.id.game_heads));
        assertEquals("50%", text(a, R.id.game_heads_rate));
        assertEquals("65.6%", text(a, R.id.game_chance)); // P(≥3 of 6) = 42/64
        assertEquals("3", text(a, R.id.turn_flips)); // turn stays flips and wins
        assertEquals("2", text(a, R.id.turn_wins));
        View card = (View) a.findViewById(R.id.game_coins).getParent().getParent().getParent();
        ((ScrollView) card.getParent().getParent()).scrollTo(0, card.getTop() - 400);
        render(a, "home-game");
    }

    @Test
    @Config(sdk = 26)
    public void oldestSupportedAndroid() {
        game().thumb = true;
        StreakActivity a = start(StreakActivity.class);
        click(a, R.id.mode_manual);
        Store.coin = new Script("TH");
        click(a, R.id.flip);
        click(a, R.id.choice_stop);
        assertEquals("Kept tails · streak over", text(a, R.id.result));
    }

    @Test
    public void infoOpensAboutPopup() throws Exception {
        MainActivity a = start(MainActivity.class);
        render(a, "home-info-icon");
        click(a, R.id.info);
        ShadowLooper.idleMainLooper();
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        assertTrue(d.isShowing());
        String msg = ((TextView) d.findViewById(android.R.id.message)).getText().toString();
        assertTrue(msg.contains("Version " + BuildConfig.VERSION_NAME));
        assertTrue(msg.contains("github.com/solutions418"));
        assertTrue(msg.contains("github.com/solutions418/okaun-flips"));
        View w = d.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(w.getWidth(), w.getHeight(), Bitmap.Config.ARGB_8888);
        w.draw(new Canvas(bmp));
        try (FileOutputStream out = new FileOutputStream(new File("build/screenshots", "about-popup.png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private void render(Activity a, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        assertTrue(root.getWidth() > 0 && root.getHeight() > 0);
        Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
