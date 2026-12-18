package io.github.solutions418.okaunflips;

import java.util.List;

/** Totals over a list of turns, and display helpers. */
public final class Stats {
    public final int flips, wins;
    public final int singleFlips, singleWins, thumbFlips, thumbWins;

    public Stats(List<Turn> turns) {
        int sf = 0, sw = 0, tf = 0, tw = 0;
        for (Turn t : turns) {
            sf += t.singleFlips;
            sw += t.singleWins;
            tf += t.thumbFlips;
            tw += t.thumbWins;
        }
        singleFlips = sf;
        singleWins = sw;
        thumbFlips = tf;
        thumbWins = tw;
        flips = sf + tf;
        wins = sw + tw;
    }

    public double percentile() {
        return Luck.percentile(singleFlips, singleWins, thumbFlips, thumbWins);
    }

    public String percent() {
        return percent(wins, flips);
    }

    /** "67%" or "—" when nothing was flipped. */
    public static String percent(int wins, int flips) {
        if (flips == 0) return "—";
        return Math.round(100.0 * wins / flips) + "%";
    }
}
