package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Flip 1–5 at once. With Krark's Thumb, choose win or loss where heads and tails both land. */
public class FlipNActivity extends Activity {
    static final long SPIN_MS = 500;
    private static final int[] CHIPS = {R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5};

    private Ui.ThumbToggle thumb;
    private SharedPreferences prefs;
    private TextView flip;
    private int n;
    /** The batch on screen (recorded or waiting for choices), and the rows built for it. */
    private Game.Batch shownBatch, rowsFor;
    private final List<View> rows = new ArrayList<>();
    private boolean animating;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_flipn);
        ((TextView) findViewById(R.id.title)).setText("Flip coins");
        findViewById(R.id.back).setOnClickListener(v -> finish());
        prefs = getSharedPreferences("ui", MODE_PRIVATE);
        n = Math.max(1, Math.min(Game.MAX_N, prefs.getInt("n", 1)));
        flip = findViewById(R.id.flip);
        thumb = new Ui.ThumbToggle(this, this::refresh);
        for (int i = 0; i < CHIPS.length; i++) {
            int count = i + 1;
            findViewById(CHIPS[i]).setOnClickListener(v -> {
                n = count;
                prefs.edit().putInt("n", n).apply();
                refresh();
            });
        }
        if (state != null && state.getString("batch") != null) {
            shownBatch = Game.Batch.decode(state.getString("batch"));
            shownBatch.recorded = true;
        }
        flip.setOnClickListener(v -> onFlip());
        findViewById(R.id.content).setOnClickListener(v -> skip());
        findViewById(R.id.undo).setOnClickListener(v -> {
            if (animating || !game().canUndo()) return;
            game().undo();
            store().save();
            shownBatch = null;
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
        if (shownBatch != null && shownBatch.recorded) out.putString("batch", shownBatch.encode());
    }

    private Store store() {
        return Store.get(this);
    }

    private Game game() {
        return store().game();
    }

    private void onFlip() {
        if (animating) {
            skip();
            return;
        }
        Game g = game();
        if (g.batch() != null) {
            Game.Batch b = g.batch();
            g.commitBatch();
            store().save();
            shownBatch = b;
            Ui.hapticResult(flip, b.wins() > 0);
            refresh();
            return;
        }
        Game.Batch b = g.flipBatch(Store.coin, n);
        store().save();
        shownBatch = b;
        animating = true;
        buildRows(b);
        refresh();
        int[] left = {0};
        for (int i = 0; i < b.flips.size(); i++) {
            Flip f = b.flips.get(i);
            View row = rows.get(i);
            CoinView c1 = row.findViewById(R.id.coin1), c2 = row.findViewById(R.id.coin2);
            left[0] += f.thumb ? 2 : 1;
            Runnable done = () -> {
                if (--left[0] == 0) {
                    animating = false;
                    refresh();
                    if (b.recorded) Ui.hapticResult(flip, b.wins() > 0);
                    else Ui.hapticTick(flip);
                }
            };
            long ms = SPIN_MS + 60L * i;
            c1.flipTo(f.first, ms, done);
            if (f.thumb) c2.flipTo(f.second, ms, done);
        }
    }

    private void skip() {
        if (!animating) return;
        for (View row : rows) {
            ((CoinView) row.findViewById(R.id.coin1)).skip();
            ((CoinView) row.findViewById(R.id.coin2)).skip();
        }
    }

    private void buildRows(Game.Batch b) {
        ViewGroup list = findViewById(R.id.results);
        list.removeAllViews();
        rows.clear();
        rowsFor = b;
        if (b == null) return;
        for (int i = 0; i < b.flips.size(); i++) {
            View row = getLayoutInflater().inflate(R.layout.flip_row, list, false);
            Flip f = b.flips.get(i);
            ((TextView) row.findViewById(R.id.index)).setText("#" + (i + 1));
            ((CoinView) row.findViewById(R.id.coin1)).setFace(f.first);
            CoinView c2 = row.findViewById(R.id.coin2);
            Ui.show(c2, f.thumb);
            c2.setFace(f.second);
            int index = i;
            row.findViewById(R.id.choose_win).setOnClickListener(v -> choose(index, true));
            row.findViewById(R.id.choose_loss).setOnClickListener(v -> choose(index, false));
            list.addView(row);
            rows.add(row);
        }
    }

    private void choose(int index, boolean won) {
        Game g = game();
        if (g.batch() == null) return;
        g.setChoice(index, won);
        store().save();
        Ui.hapticTick(flip);
        refresh();
    }

    void refresh() {
        Game g = game();
        Game.Batch pending = g.batch();
        Game.Batch b = pending != null ? pending : shownBatch;
        if (b != rowsFor && !animating) buildRows(b);

        for (int i = 0; i < CHIPS.length; i++) {
            View chip = findViewById(CHIPS[i]);
            chip.setSelected(i + 1 == n);
            Ui.enable(chip, pending == null && !animating);
        }
        thumb.refresh();
        thumb.setEnabled(pending == null && !animating);
        Ui.undoButton(findViewById(R.id.undo), g);
        if (animating) Ui.enable(findViewById(R.id.undo), false);
        text(R.id.turn_summary, Ui.turnSummary(g));

        if (!animating && b != null) {
            for (int i = 0; i < rows.size(); i++) refreshRow(rows.get(i), b.flips.get(i),
                    b.won.get(i), pending != null);
        } else {
            for (View row : rows) {
                Ui.show(row.findViewById(R.id.outcome), false);
                Ui.show(row.findViewById(R.id.choice), false);
            }
        }

        TextView summary = findViewById(R.id.summary);
        if (animating) summary.setText("Flipping…");
        else if (b == null) summary.setText(g.thumb ? "Each flip uses two coins" : "One coin per flip");
        else if (pending != null) summary.setText("Heads and tails both landed: pick win or loss");
        else summary.setText(b.wins() + " of " + b.flips.size() + " won");

        if (animating) {
            flip.setText("Skip");
        } else if (pending != null) {
            flip.setText("Record: " + pending.wins() + " of " + pending.flips.size() + " won");
        } else if (g.thumb) {
            flip.setText("Flip " + n + (n == 1 ? " time" : " times") + " (" + 2 * n + " coins)");
        } else {
            flip.setText("Flip " + n + (n == 1 ? " coin" : " coins"));
        }
    }

    private void refreshRow(View row, Flip f, boolean won, boolean pending) {
        boolean choose = pending && f.mixed();
        Ui.show(row.findViewById(R.id.choice), choose);
        TextView outcome = row.findViewById(R.id.outcome);
        Ui.show(outcome, !choose);
        outcome.setText(won ? "Win" : "Loss");
        outcome.setTextColor(getColor(won ? R.color.win : R.color.loss));
        row.findViewById(R.id.choose_win).setSelected(won);
        row.findViewById(R.id.choose_loss).setSelected(!won);
        boolean fade = f.mixed();
        ((CoinView) row.findViewById(R.id.coin1)).setDim(fade && f.first != won);
        ((CoinView) row.findViewById(R.id.coin2)).setDim(fade && f.second != won);
        row.setContentDescription("Flip " + (rows.indexOf(row) + 1) + ": " + f.code() + ", "
                + (won ? "win" : "loss"));
    }

    private void text(int id, CharSequence s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
