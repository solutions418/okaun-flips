package io.github.solutions418.okaunflips;

/**
 * One flip: one resolved result. Without Krark's Thumb it is one coin; with the thumb it is
 * two coins and the player keeps the one they choose. Either way it counts as one flip.
 */
public final class Flip {
    public final boolean thumb;
    /** First coin, true = heads. */
    public final boolean first;
    /** Second coin (only meaningful when {@link #thumb}). */
    public final boolean second;

    private Flip(boolean thumb, boolean first, boolean second) {
        this.thumb = thumb;
        this.first = first;
        this.second = second;
    }

    public static Flip single(boolean heads) {
        return new Flip(false, heads, false);
    }

    public static Flip thumb(boolean first, boolean second) {
        return new Flip(true, first, second);
    }

    /** Tosses the coin(s) for one flip. */
    public static Flip toss(Coin coin, boolean thumb) {
        boolean a = coin.heads();
        return thumb ? thumb(a, coin.heads()) : single(a);
    }

    /** At least one coin is heads, so the flip can be kept as a win. */
    public boolean canWin() {
        return first || (thumb && second);
    }

    /** At least one coin is tails, so the flip can be kept as a loss. */
    public boolean canLose() {
        return !first || (thumb && !second);
    }

    /** Heads and tails both showing: the player chooses (thumb only). */
    public boolean mixed() {
        return canWin() && canLose();
    }

    /** Heads showing: 0–1, or 0–2 with the thumb. */
    public int headCount() {
        return (first ? 1 : 0) + (thumb && second ? 1 : 0);
    }

    /** "H", "T", or two letters with the thumb ("HT"). */
    public String code() {
        String a = first ? "H" : "T";
        return thumb ? a + (second ? "H" : "T") : a;
    }

    public static Flip parse(String code) {
        if (code.length() == 1) return single(code.charAt(0) == 'H');
        if (code.length() == 2) return thumb(code.charAt(0) == 'H', code.charAt(1) == 'H');
        throw new IllegalArgumentException("Bad flip: " + code);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Flip && ((Flip) o).code().equals(code());
    }

    @Override
    public int hashCode() {
        return code().hashCode();
    }

    @Override
    public String toString() {
        return code();
    }
}
