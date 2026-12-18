package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One past game: totals, each turn, and delete. */
public class GameDetailActivity extends Activity {
    static final String EXTRA_STARTED = "started";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_detail);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        long started = getIntent().getLongExtra(EXTRA_STARTED, -1);
        GameRecord g = Store.get(this).history().find(started);
        if (g == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.title)).setText("Game");
        Stats s = g.stats;
        text(R.id.when, HistoryActivity.when(this, g) + " · lasted " + DateUtils.formatElapsedTime(
                Math.max(0, (g.endedAt - g.startedAt) / 1000)));
        text(R.id.flips, String.valueOf(s.coins));
        text(R.id.wins, s.headsKnown() ? String.valueOf(s.heads) : "—");
        text(R.id.pct, s.headsRate());
        text(R.id.luck, Luck.percent(s.chance()));
        int best = 0;
        for (Turn t : g.turns) best = Math.max(best, t.wins());
        text(R.id.extra, s.wins + " of " + s.flips + " flips won (" + s.percent() + ") · "
                + g.turns.size() + (g.turns.size() == 1 ? " turn" : " turns")
                + " · " + s.thumbFlips + " with Krark’s Thumb"
                + " · best turn " + best + (best == 1 ? " win" : " wins") + " (Okaun ×"
                + Okaun.format(Okaun.pt(1, best)) + ")");

        ViewGroup turns = findViewById(R.id.turns);
        for (Turn t : g.turns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(10), 0, dp(10));
            TextView name = cell("Turn " + t.number, R.color.text_secondary);
            TextView value = cell(t.wins() + " of " + t.flips() + " won · "
                    + Stats.percent(t.wins(), t.flips()), R.color.text_primary);
            name.setLayoutParams(new LinearLayout.LayoutParams(dp(90), -2));
            row.addView(name);
            row.addView(value);
            turns.addView(row);
        }

        findViewById(R.id.delete).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete this game?")
                .setMessage("It will be removed from history. This can’t be undone.")
                .setPositiveButton("Delete", (d, w) -> {
                    Store.get(this).deleteGame(g.startedAt);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show());
    }

    private TextView cell(String s, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(16);
        t.setTextColor(getColor(color));
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void text(int id, CharSequence s) {
        ((TextView) findViewById(id)).setText(s);
    }
}
