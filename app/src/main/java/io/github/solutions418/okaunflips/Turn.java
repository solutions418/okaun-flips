package io.github.solutions418.okaunflips;

/**
 * Counters for one turn. Flips are kept apart by whether Krark's Thumb was on, because a
 * thumb flip is won 75% of the time instead of 50%, which matters for the luck percentile.
 */
public final class Turn {
    public final int number;
    /** Single-coin flips done / won. */
    public int singleFlips, singleWins;
    /** Krark's Thumb flips done / won. */
    public int thumbFlips, thumbWins;

    public Turn(int number) {
        this.number = number;
    }

    public Turn(int number, int singleFlips, int singleWins, int thumbFlips, int thumbWins) {
        this.number = number;
        this.singleFlips = singleFlips;
        this.singleWins = singleWins;
        this.thumbFlips = thumbFlips;
        this.thumbWins = thumbWins;
        check();
    }

    public int flips() {
        return singleFlips + thumbFlips;
    }

    public int wins() {
        return singleWins + thumbWins;
    }

    public void add(boolean thumb, boolean won) {
        if (thumb) {
            thumbFlips++;
            if (won) thumbWins++;
        } else {
            singleFlips++;
            if (won) singleWins++;
        }
    }

    public Turn copy() {
        return new Turn(number, singleFlips, singleWins, thumbFlips, thumbWins);
    }

    /**
     * Sets this turn's totals to {@code flips} / {@code wins} (a manual correction). Wins and
     * losses that are added go to the kind of flip currently selected ({@code thumb}); ones that
     * are taken away come from that kind first, then from the other.
     */
    public void correct(int flips, int wins, boolean thumb) {
        if (flips < 0 || wins < 0 || wins > flips) {
            throw new IllegalArgumentException("Need 0 ≤ wins ≤ flips");
        }
        int[] w = thumb ? new int[]{thumbWins, singleWins} : new int[]{singleWins, thumbWins};
        int[] l = thumb
                ? new int[]{thumbFlips - thumbWins, singleFlips - singleWins}
                : new int[]{singleFlips - singleWins, thumbFlips - thumbWins};
        shift(w, wins - (w[0] + w[1]));
        shift(l, (flips - wins) - (l[0] + l[1]));
        int pw = w[0], ow = w[1], pl = l[0], ol = l[1];
        if (thumb) {
            thumbWins = pw;
            thumbFlips = pw + pl;
            singleWins = ow;
            singleFlips = ow + ol;
        } else {
            singleWins = pw;
            singleFlips = pw + pl;
            thumbWins = ow;
            thumbFlips = ow + ol;
        }
        check();
    }

    /** Adds delta to slot 0, or removes it from slot 0 first, then slot 1. */
    private static void shift(int[] slots, int delta) {
        if (delta >= 0) {
            slots[0] += delta;
            return;
        }
        int take = Math.min(slots[0], -delta);
        slots[0] -= take;
        slots[1] -= (-delta - take);
    }

    private void check() {
        if (singleWins < 0 || thumbWins < 0 || singleWins > singleFlips || thumbWins > thumbFlips) {
            throw new IllegalStateException("Bad turn counters " + encode());
        }
    }

    public String encode() {
        return number + "," + singleFlips + "," + singleWins + "," + thumbFlips + "," + thumbWins;
    }

    public static Turn decode(String s) {
        String[] p = s.split(",");
        return new Turn(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                Integer.parseInt(p[3]), Integer.parseInt(p[4]));
    }
}
