package io.github.solutions418.okaunflips;

/**
 * Counters for one turn: flips done/won (kept apart by whether Krark's Thumb was on), and the
 * physical coins tossed and how many landed heads (a thumb flip is two coins).
 */
public final class Turn {
    public final int number;
    /** Single-coin flips done / won. */
    public int singleFlips, singleWins;
    /** Krark's Thumb flips done / won. */
    public int thumbFlips, thumbWins;
    /** Physical coins tossed, and how many landed heads (-1 if not known: saved by 1.0). */
    public int coins, heads;

    public Turn(int number) {
        this.number = number;
    }

    public Turn(int number, int singleFlips, int singleWins, int thumbFlips, int thumbWins,
                int coins, int heads) {
        this(number, singleFlips, singleWins, thumbFlips, thumbWins);
        this.coins = coins;
        this.heads = heads;
    }

    public boolean headsKnown() {
        return heads >= 0;
    }

    /** Without coin counts (from version 1.0): heads are only known if no thumb flips. */
    public Turn(int number, int singleFlips, int singleWins, int thumbFlips, int thumbWins) {
        this.number = number;
        this.coins = singleFlips + 2 * thumbFlips;
        this.heads = thumbFlips == 0 ? singleWins : -1;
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

    /** Records a resolved flip: its coins and heads, and whether it was kept as a win. */
    public void add(Flip f, boolean won) {
        coins += f.thumb ? 2 : 1;
        if (heads >= 0) heads += f.headCount();
        boolean thumb = f.thumb;
        if (thumb) {
            thumbFlips++;
            if (won) thumbWins++;
        } else {
            singleFlips++;
            if (won) singleWins++;
        }
    }

    public Turn copy() {
        return new Turn(number, singleFlips, singleWins, thumbFlips, thumbWins, coins, heads);
    }

    /**
     * Sets this turn's totals to {@code flips} / {@code wins} (a manual correction). Wins and
     * losses that are added go to the kind of flip currently selected ({@code thumb}); ones that
     * are taken away come from that kind first, then from the other. Coins and heads are not
     * changed: they record what the coins actually showed.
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
        return number + "," + singleFlips + "," + singleWins + "," + thumbFlips + "," + thumbWins
                + "," + coins + "," + heads;
    }

    public static Turn decode(String s) {
        String[] p = s.split(",");
        if (p.length >= 7) {
            return new Turn(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                    Integer.parseInt(p[6]));
        }
        return new Turn(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                Integer.parseInt(p[3]), Integer.parseInt(p[4]));
    }
}
