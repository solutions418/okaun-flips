package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Past games, newest first. */
public class HistoryActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_history);
        ((TextView) findViewById(R.id.title)).setText("History");
        findViewById(R.id.back).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        ViewGroup list = findViewById(R.id.list);
        list.removeAllViews();
        History h = Store.get(this).history();
        if (h.games().isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No finished games yet.\nTap New game on the home screen to save the "
                    + "current game here.");
            empty.setTextColor(getColor(R.color.text_secondary));
            empty.setTextSize(16);
            empty.setPadding(0, 48, 0, 0);
            list.addView(empty);
            return;
        }
        for (GameRecord g : h.games()) {
            View row = getLayoutInflater().inflate(R.layout.history_row, list, false);
            ((TextView) row.findViewById(R.id.date)).setText(when(this, g));
            ((TextView) row.findViewById(R.id.line)).setText(line(g));
            row.setOnClickListener(v -> startActivity(new Intent(this, GameDetailActivity.class)
                    .putExtra(GameDetailActivity.EXTRA_STARTED, g.startedAt)));
            list.addView(row);
        }
    }

    static String when(Context c, GameRecord g) {
        return DateUtils.formatDateTime(c, g.startedAt, DateUtils.FORMAT_SHOW_DATE
                | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_WEEKDAY
                | DateUtils.FORMAT_ABBREV_ALL | DateUtils.FORMAT_SHOW_YEAR);
    }

    static String line(GameRecord g) {
        Stats s = g.stats;
        String heads = s.headsKnown() ? s.heads + " heads" : "heads not counted";
        return s.coins + (s.coins == 1 ? " flip" : " flips") + " · " + heads + " · "
                + s.headsRate() + " · " + Luck.percent(s.chance()) + " this lucky";
    }
}
