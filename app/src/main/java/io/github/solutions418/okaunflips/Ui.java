package io.github.solutions418.okaunflips;

import android.app.Activity;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** Small helpers shared by the screens. */
final class Ui {
    private Ui() {
    }

    static void enable(View v, boolean enabled) {
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : 0.35f);
    }

    static void show(View v, boolean visible) {
        v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    static void hapticResult(View v, boolean won) {
        int c;
        if (Build.VERSION.SDK_INT >= 30) {
            c = won ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT;
        } else {
            c = won ? HapticFeedbackConstants.KEYBOARD_TAP : HapticFeedbackConstants.LONG_PRESS;
        }
        v.performHapticFeedback(c);
    }

    static void hapticTick(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    static void undoButton(TextView undo, Game g) {
        enable(undo, g.canUndo());
        undo.setText(g.canUndo() ? "Undo " + g.undoLabel() : "Undo");
    }

    /** "This turn: 7 flips · 5 won · Okaun 128/128" */
    static String turnSummary(Game g) {
        Turn t = g.turn();
        return "Turn " + t.number + ": " + t.flips() + (t.flips() == 1 ? " flip" : " flips")
                + " · " + t.wins() + " won · Okaun " + g.okaunPt();
    }

    /**
     * "Chance of 4 wins in a row: 6.3% (1 in 16)". A plain flip wins 1/2 of the time, a Krark's
     * Thumb flip 3/4. Empty for no wins.
     */
    static String streakChance(int singleWins, int thumbWins) {
        int wins = singleWins + thumbWins;
        if (wins == 0) return "";
        double p = Luck.streak(singleWins, thumbWins);
        String with = thumbWins == 0 ? ""
                : singleWins == 0 ? " with Krark’s Thumb"
                : " (" + thumbWins + " with Krark’s Thumb)";
        String oneIn = Luck.oneIn(p);
        return "Chance of " + wins + (wins == 1 ? " win" : " wins") + " in a row" + with + ": "
                + Luck.percent(p) + (oneIn == null ? "" : " (" + oneIn + ")");
    }

    /** Flip codes coloured green (won) or red (lost), e.g. "H  HT  TT". */
    static CharSequence log(Activity a, List<Flip> flips, List<Boolean> won, int count) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append("  ");
            int start = sb.length();
            sb.append(flips.get(i).code());
            int color = a.getColor(won.get(i) ? R.color.win : R.color.loss);
            sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    /** Wires the Krark's Thumb card included on every screen. */
    static final class ThumbToggle {
        private final Activity activity;
        private final View card;
        private final TextView state, hint;
        private final Runnable onChange;

        ThumbToggle(Activity a, Runnable onChange) {
            activity = a;
            this.onChange = onChange;
            card = a.findViewById(R.id.thumb_toggle);
            state = a.findViewById(R.id.thumb_state);
            hint = a.findViewById(R.id.thumb_hint);
            card.setOnClickListener(v -> {
                Store s = Store.get(activity);
                s.game().thumb = !s.game().thumb;
                s.save();
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                refresh();
                if (this.onChange != null) this.onChange.run();
            });
            card.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(Switch.class.getName());
                    info.setCheckable(true);
                    info.setChecked(Store.get(activity).game().thumb);
                }
            });
            refresh();
        }

        void refresh() {
            boolean on = Store.get(activity).game().thumb;
            card.setActivated(on);
            state.setActivated(on);
            state.setText(on ? "ON" : "OFF");
            hint.setText(on ? "2 coins per flip · keep the one you want" : "1 coin per flip");
        }

        void setEnabled(boolean enabled) {
            enable(card, enabled);
        }
    }
}
