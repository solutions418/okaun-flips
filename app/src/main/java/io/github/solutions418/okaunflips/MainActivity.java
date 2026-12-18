package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Date;

/** Home: Okaun's P/T, the thumb toggle, turn and game stats, and the way to everything else. */
public class MainActivity extends Activity {
    private Ui.ThumbToggle thumb;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        thumb = new Ui.ThumbToggle(this, null);

        findViewById(R.id.open_streak).setOnClickListener(
                v -> startActivity(new Intent(this, StreakActivity.class)));
        findViewById(R.id.open_coins).setOnClickListener(
                v -> startActivity(new Intent(this, FlipNActivity.class)));
        findViewById(R.id.history).setOnClickListener(
                v -> startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.undo).setOnClickListener(v -> {
            Store s = store();
            if (!s.game().canUndo()) return;
            s.game().undo();
            s.save();
            refresh();
        });
        findViewById(R.id.new_turn).setOnClickListener(v -> {
            store().game().newTurn();
            store().save();
            Ui.hapticTick(v);
            refresh();
        });
        findViewById(R.id.doublings_plus).setOnClickListener(v -> adjust(+1));
        findViewById(R.id.doublings_minus).setOnClickListener(v -> adjust(-1));
        findViewById(R.id.edit_turn).setOnClickListener(v -> editTurn());
        findViewById(R.id.edit_base).setOnClickListener(v -> editBase());
        findViewById(R.id.new_game).setOnClickListener(v -> confirmNewGame());

        ((TextView) findViewById(R.id.about)).setText(about());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private Store store() {
        return Store.get(this);
    }

    void refresh() {
        Game g = store().game();
        Turn t = g.turn();
        Stats gs = g.gameStats();
        thumb.refresh();

        text(R.id.game_label, "Game started " + DateFormat.getTimeFormat(this).format(new Date(g.startedAt))
                + (sameDay(g.startedAt) ? "" : ", " + DateFormat.getMediumDateFormat(this)
                .format(new Date(g.startedAt))));

        text(R.id.okaun_pt, g.okaunPt());
        int d = g.doublings();
        String wins = t.wins() + (t.wins() == 1 ? " win" : " wins") + " this turn";
        String adj = g.okaunAdjust == 0 ? "" : (g.okaunAdjust > 0 ? " +" : " −")
                + Math.abs(g.okaunAdjust) + " manual";
        text(R.id.okaun_detail, wins + adj + " → doubled " + d + (d == 1 ? " time" : " times"));
        text(R.id.edit_base, "Base " + g.basePower + "/" + g.baseToughness);
        String num = String.valueOf(d);
        android.text.SpannableString ds = new android.text.SpannableString(num + "\n"
                + (d == 1 ? "doubling" : "doublings"));
        ds.setSpan(new android.text.style.RelativeSizeSpan(1.9f), 0, num.length(), 0);
        ((TextView) findViewById(R.id.doublings)).setText(ds);
        Ui.enable(findViewById(R.id.doublings_minus), d > 0);

        text(R.id.turn_label, "Turn " + t.number);
        text(R.id.turn_flips, String.valueOf(t.flips()));
        text(R.id.turn_wins, String.valueOf(t.wins()));
        text(R.id.turn_pct, Stats.percent(t.wins(), t.flips()));

        text(R.id.game_flips, String.valueOf(gs.flips));
        text(R.id.game_wins, String.valueOf(gs.wins));
        text(R.id.game_pct, gs.percent());
        double p = gs.percentile();
        text(R.id.game_luck, Luck.label(p));
        text(R.id.luck_text, Double.isNaN(p)
                ? "Flip to see how lucky you are."
                : "Luckier than about " + Math.round(p) + "% of players making the same flips.");

        Ui.undoButton(findViewById(R.id.undo), g);
    }

    private void adjust(int delta) {
        Game g = store().game();
        if (delta < 0 && g.doublings() == 0) return;
        // Never let the adjustment push the count below zero, so + always adds one back.
        g.okaunAdjust = Math.max(g.okaunAdjust + delta, -g.turn().wins());
        store().save();
        refresh();
    }

    private void editTurn() {
        Game g = store().game();
        Dialogs.numbers(this, "Edit turn " + g.turn().number,
                "Fix this turn’s counts. Game totals change by the difference.",
                "Flips done", g.turn().flips(), "Flips won", g.turn().wins(),
                Correction::validate,
                (flips, wins) -> {
                    store().game().correctTurn(flips, wins);
                    store().save();
                    refresh();
                });
    }

    private void editBase() {
        Game g = store().game();
        Dialogs.numbers(this, "Okaun’s base power/toughness", null,
                "Power", g.basePower, "Toughness", g.baseToughness,
                (a, b) -> {
                    Integer p = Correction.parse(a), t = Correction.parse(b);
                    if (p == null || t == null || p > Okaun.MAX_BASE || t > Okaun.MAX_BASE) {
                        return "Enter whole numbers from 0 to " + Okaun.MAX_BASE;
                    }
                    return null;
                },
                (p, t) -> {
                    store().game().basePower = p;
                    store().game().baseToughness = t;
                    store().save();
                    refresh();
                });
    }

    private void confirmNewGame() {
        Stats s = store().game().gameStats();
        int turns = store().game().turns().size();
        String msg = s.flips == 0
                ? "Nothing has been flipped this game, so it won’t be added to history."
                : "This game (" + s.flips + (s.flips == 1 ? " flip" : " flips") + " over " + turns
                + (turns == 1 ? " turn" : " turns") + ") will be saved to history.";
        new AlertDialog.Builder(this)
                .setTitle("End this game?")
                .setMessage(msg)
                .setPositiveButton("New game", (d, w) -> {
                    boolean saved = store().newGame(System.currentTimeMillis());
                    if (saved) Toast.makeText(this, "Game saved to history", Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private CharSequence about() {
        String version = "";
        try {
            version = " " + getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        String credit = "App design by Sheep627";
        String body = credit + "\n"
                + "Sheep627 designed this app’s concept, rules and screens for an "
                + "Okaun, Eye of Chaos and Zndrsplt, Eye of Wisdom Commander deck, "
                + "where heads is always a win.\n\n"
                + "Okaun Flips" + version + " · No ads, no tracking, no internet. "
                + "Everything stays on this phone.\n"
                + "Unofficial fan tool, not affiliated with Wizards of the Coast.";
        android.text.SpannableString span = new android.text.SpannableString(body);
        span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0,
                credit.length(), 0);
        span.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.accent)), 0,
                credit.length(), 0);
        span.setSpan(new android.text.style.RelativeSizeSpan(1.15f), 0, credit.length(), 0);
        return span;
    }

    private static boolean sameDay(long t) {
        return android.text.format.DateUtils.isToday(t);
    }

    private void text(int id, CharSequence s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
