package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Flip until you lose: auto (all at once) or manual (one tap per flip, rules enforced). */
public class StreakActivity extends Activity {
    static final long SPIN_MS = 450;
    static final long AUTO_SPIN_MS = 280;

    private Ui.ThumbToggle thumb;
    private CoinView coin1, coin2;
    private TextView flip;
    private SharedPreferences prefs;
    private boolean auto;

    /** The last auto streak, and how many of its flips have been shown so far. */
    private List<Flip> autoFlips;
    private int shown;
    private boolean animating, skipRequested;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_streak);
        ((TextView) findViewById(R.id.title)).setText("Flip streak");
        findViewById(R.id.back).setOnClickListener(v -> finish());
        prefs = getSharedPreferences("ui", MODE_PRIVATE);
        auto = prefs.getBoolean("streak_auto", true);
        coin1 = findViewById(R.id.coin1);
        coin2 = findViewById(R.id.coin2);
        flip = findViewById(R.id.flip);
        thumb = new Ui.ThumbToggle(this, this::refresh);

        if (state != null && state.getString("auto_flips") != null) {
            autoFlips = new ArrayList<>();
            for (String c : TextUtils.split(state.getString("auto_flips"), ",")) autoFlips.add(Flip.parse(c));
            shown = autoFlips.size();
        }

        findViewById(R.id.mode_auto).setOnClickListener(v -> setMode(true));
        findViewById(R.id.mode_manual).setOnClickListener(v -> setMode(false));
        findViewById(R.id.coins).setOnClickListener(v -> skip());
        findViewById(R.id.content).setOnClickListener(v -> skip());
        flip.setOnClickListener(v -> onFlip());
        findViewById(R.id.choice_continue).setOnClickListener(v -> {
            if (!game().canContinue()) return;
            game().manualContinue();
            store().save();
            Ui.hapticResult(v, true);
            refresh();
        });
        findViewById(R.id.choice_stop).setOnClickListener(v -> {
            if (!game().canStop()) return;
            game().manualStop();
            store().save();
            Ui.hapticResult(v, false);
            refresh();
        });
        findViewById(R.id.undo).setOnClickListener(v -> {
            if (animating || !game().canUndo()) return;
            game().undo();
            store().save();
            autoFlips = null;
            refresh();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (autoFlips != null) {
            List<String> codes = new ArrayList<>();
            for (Flip f : autoFlips) codes.add(f.code());
            out.putString("auto_flips", TextUtils.join(",", codes));
        }
    }

    private Store store() {
        return Store.get(this);
    }

    private Game game() {
        return store().game();
    }

    private void setMode(boolean auto) {
        if (animating || this.auto == auto) return;
        this.auto = auto;
        prefs.edit().putBoolean("streak_auto", auto).apply();
        refresh();
    }

    private void onFlip() {
        if (animating) {
            skip();
            return;
        }
        Game g = game();
        if (auto) {
            autoFlips = g.autoStreak(Store.coin);
            store().save();
            shown = 0;
            animating = true;
            skipRequested = false;
            refresh();
            stepAuto();
        } else {
            if (g.streak().pending != null) return;
            Flip f = g.manualFlip(Store.coin);
            store().save();
            animating = true;
            skipRequested = false;
            refresh();
            spin(f, SPIN_MS, () -> {
                animating = false;
                refresh();
                if (f.thumb) Ui.hapticTick(flip);
                else Ui.hapticResult(flip, f.canWin());
            });
        }
    }

    /** Shows the auto streak one flip at a time. */
    private void stepAuto() {
        if (skipRequested || shown >= autoFlips.size()) {
            shown = autoFlips.size();
            animating = false;
            refresh();
            Ui.hapticResult(flip, false);
            return;
        }
        Flip f = autoFlips.get(shown);
        spin(f, AUTO_SPIN_MS, () -> {
            shown++;
            if (!skipRequested && shown < autoFlips.size()) Ui.hapticTick(flip);
            refresh();
            stepAuto();
        });
    }

    private void spin(Flip f, long ms, Runnable done) {
        Ui.show(coin2, f.thumb);
        coin1.setDim(false);
        coin2.setDim(false);
        if (f.thumb) {
            coin1.flipTo(f.first, ms, null);
            coin2.flipTo(f.second, ms, done);
        } else {
            coin1.flipTo(f.first, ms, done);
        }
    }

    private void skip() {
        if (!animating) return;
        skipRequested = true;
        coin1.skip();
        coin2.skip();
    }

    /** Shows a flip's coins; for a thumb flip with heads and tails, fades the coin not kept. */
    private void show(Flip f, Boolean keptWin) {
        coin1.setFace(f.first);
        Ui.show(coin2, f.thumb);
        coin2.setFace(f.second);
        boolean fade = f.thumb && f.mixed() && keptWin != null;
        coin1.setDim(fade && f.first != keptWin);
        coin2.setDim(fade && f.second != keptWin);
    }

    private void blank() {
        coin1.setFace(null);
        coin2.setFace(null);
        coin1.setDim(false);
        coin2.setDim(false);
        Ui.show(coin2, game().thumb);
    }

    void refresh() {
        Game g = game();
        Game.Streak st = g.streak();
        findViewById(R.id.mode_auto).setSelected(auto);
        findViewById(R.id.mode_manual).setSelected(!auto);
        Ui.enable(findViewById(R.id.mode_auto), !animating);
        Ui.enable(findViewById(R.id.mode_manual), !animating);
        thumb.refresh();
        thumb.setEnabled(!animating);
        text(R.id.mode_hint, auto
                ? (g.thumb ? "Flips until tails + tails. Any heads is a win." : "Flips until the first tails.")
                : (g.thumb ? "One flip per tap. Keep heads to continue, or tails to stop."
                : "One flip per tap. Tails ends the streak."));
        Ui.undoButton(findViewById(R.id.undo), g);
        if (animating) Ui.enable(findViewById(R.id.undo), false);
        text(R.id.turn_summary, Ui.turnSummary(g));

        if (auto) refreshAuto(g);
        else refreshManual(g, st);
    }

    private void refreshAuto(Game g) {
        Ui.show(findViewById(R.id.choice_row), false);
        Ui.show(flip, true);
        if (autoFlips == null) {
            if (!animating) blank();
            text(R.id.result, "Ready");
            text(R.id.streak, "");
            text(R.id.streak_chance, "");
            text(R.id.log, "");
            flip.setText("Flip until I lose");
            return;
        }
        List<Boolean> won = new ArrayList<>();
        int wins = 0, thumbWins = 0;
        for (int i = 0; i < autoFlips.size(); i++) {
            boolean w = autoFlips.get(i).canWin();
            won.add(w);
            if (w && i < shown) {
                wins++;
                if (autoFlips.get(i).thumb) thumbWins++;
            }
        }
        text(R.id.streak_chance, Ui.streakChance(wins - thumbWins, thumbWins));
        ((TextView) findViewById(R.id.log)).setText(Ui.log(this, autoFlips, won, shown));
        if (animating) {
            text(R.id.result, "Flipping…");
            text(R.id.streak, wins + (wins == 1 ? " win" : " wins") + " so far");
            flip.setText("Skip");
        } else {
            Flip last = autoFlips.get(autoFlips.size() - 1);
            show(last, last.canWin());
            text(R.id.result, last.canWin() ? "Stopped" : (last.thumb ? "Tails + tails · lost" : "Tails · lost"));
            text(R.id.streak, wins + (wins == 1 ? " win" : " wins") + " in a row");
            flip.setText("Flip another streak");
        }
    }

    private void refreshManual(Game g, Game.Streak st) {
        text(R.id.log, "");
        text(R.id.streak_chance, Ui.streakChance(st.wins - st.thumbWins, st.thumbWins));
        boolean deciding = st.pending != null && !animating;
        Ui.show(findViewById(R.id.choice_row), deciding);
        Ui.show(flip, !deciding);
        text(R.id.streak, st.last == null && st.pending == null ? ""
                : (st.over ? "Streak ended at " : "Streak: ") + st.wins + (st.wins == 1 ? " win" : " wins"));
        if (animating) {
            text(R.id.result, "Flipping…");
            flip.setText("Skip");
            return;
        }
        if (deciding) {
            Flip p = st.pending;
            show(p, null);
            text(R.id.result, face(p.first) + " + " + face(p.second));
            boolean c = g.canContinue(), s = g.canStop();
            Ui.show(findViewById(R.id.choice_continue), c);
            Ui.show(findViewById(R.id.choice_stop), s);
            Ui.show(findViewById(R.id.choice_gap), c && s);
            return;
        }
        if (st.last == null) {
            blank();
            text(R.id.result, "Tap Flip to start a streak");
            flip.setText("Flip");
            return;
        }
        show(st.last, st.lastWon);
        if (st.last.thumb) {
            text(R.id.result, st.lastWon ? "Kept heads · win!" : "Kept tails · streak over");
        } else {
            text(R.id.result, st.lastWon ? "Heads · win!" : "Tails · streak over");
        }
        flip.setText(st.over ? "Start a new streak" : "Flip again");
    }

    private static String face(boolean heads) {
        return heads ? "Heads" : "Tails";
    }

    private void text(int id, CharSequence s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
