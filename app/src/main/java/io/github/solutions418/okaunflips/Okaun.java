package io.github.solutions418.okaunflips;

import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.Locale;

/** Okaun, Eye of Chaos: each coin flip won doubles its power and toughness. */
public final class Okaun {
    private Okaun() {
    }

    public static final int DEFAULT_BASE = 4;
    public static final int MAX_BASE = 9999;

    /** base × 2^doublings, exactly. */
    public static BigInteger pt(int base, int doublings) {
        if (base < 0 || doublings < 0) throw new IllegalArgumentException();
        return BigInteger.valueOf(base).shiftLeft(doublings);
    }

    /** Wins counted for Okaun: this turn's wins plus a manual adjustment, never below zero. */
    public static int doublings(int turnWins, int adjust) {
        return Math.max(0, turnWins + adjust);
    }

    /** Full number with separators up to 12 digits, otherwise scientific (1.23e15). */
    public static String format(BigInteger v) {
        String digits = v.toString();
        if (digits.length() <= 12) {
            return NumberFormat.getIntegerInstance(Locale.getDefault()).format(v);
        }
        int exp = digits.length() - 1;
        return digits.charAt(0) + "." + digits.substring(1, 3) + "e" + exp;
    }

    public static String formatPt(int basePower, int baseToughness, int doublings) {
        return format(pt(basePower, doublings)) + "/" + format(pt(baseToughness, doublings));
    }
}
