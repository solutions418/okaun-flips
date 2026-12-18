package io.github.solutions418.okaunflips;

import java.util.List;

/** Totals over a list of turns, and display helpers. */
public final class Stats {
    public final int flips, wins;
    public final int singleFlips, singleWins, thumbFlips, thumbWins;
    /** Physical coins tossed (a thumb flip is two) and heads among them; heads -1 if unknown. */
    public final int coins, heads;

    public Stats(List<Turn> turns) {
        int sf = 0, sw = 0, tf = 0, tw = 0, c = 0, h = 0;
        boolean known = true;
        for (Turn t : turns) {
            sf += t.singleFlips;
            sw += t.singleWins;
            tf += t.thumbFlips;
            tw += t.thumbWins;
            c += t.coins;
            if (t.headsKnown()) h += t.heads;
            else known = false;
        }
        singleFlips = sf;
        singleWins = sw;
        thumbFlips = tf;
        thumbWins = tw;
        flips = sf + tf;
        wins = sw + tw;
        coins = c;
        heads = known ? h : -1;
    }

    public boolean headsKnown() {
        return heads >= 0;
    }

    /** Chance of at least this many heads from this many coins; NaN if none or unknown. */
    public double chance() {
        return headsKnown() ? Luck.atLeast(coins, heads) : Double.NaN;
    }

    public String percent() {
        return percent(wins, flips);
    }

    /** Share of coins that landed heads, e.g. "60%", or "—". */
    public String headsRate() {
        return headsKnown() ? percent(heads, coins) : "—";
    }

    /** "67%" or "—" when nothing was flipped. */
    public static String percent(int wins, int flips) {
        if (flips == 0) return "—";
        return Math.round(100.0 * wins / flips) + "%";
    }
}
