package io.github.solutions418.okaunflips;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.NumberFormat;
import java.util.Locale;

/** Probabilities of coin results, and how to show them. */
public final class Luck {
    private Luck() {
    }

    /** Chance one plain flip is won (heads). */
    public static final double SINGLE = 0.5;
    /** Chance one Krark's Thumb flip is won (at least one of two coins heads). */
    public static final double THUMB = 0.75;

    /**
     * Chance that {@code coins} fair coins land at least {@code heads} heads: how often you'd
     * do this well or better. NaN with no coins.
     */
    public static double atLeast(int coins, int heads) {
        if (coins <= 0) return Double.NaN;
        if (heads <= 0) return 1;
        if (heads > coins) return 0;
        if (coins <= 1000) {
            // Exact for small counts: halve Pascal's triangle row by row.
            double[] p = new double[coins + 1];
            p[0] = 1;
            for (int n = 1; n <= coins; n++) {
                p[n] = p[n - 1] / 2;
                for (int i = n - 1; i > 0; i--) p[i] = (p[i] + p[i - 1]) / 2;
                p[0] /= 2;
            }
            double sum = 0;
            for (int i = coins; i >= heads; i--) sum += p[i]; // small terms first
            return Math.min(1, sum);
        }
        double[] lf = new double[coins + 1];
        for (int i = 1; i <= coins; i++) lf[i] = lf[i - 1] + Math.log(i);
        double logHalfN = coins * Math.log(0.5);
        double sum = 0;
        for (int i = heads; i <= coins; i++) {
            sum += Math.exp(lf[coins] - lf[i] - lf[coins - i] + logHalfN);
        }
        return Math.min(1, sum);
    }

    /** Chance of winning a streak: 1/2 for each plain win, 3/4 for each thumb win. */
    public static double streak(int singleWins, int thumbWins) {
        return Math.pow(SINGLE, singleWins) * Math.pow(THUMB, thumbWins);
    }

    /**
     * A probability as a percentage with at least one decimal: "30.4%", "0.0034%",
     * ">99.9%", "100.0%", "<0.000001%", or "—" for NaN.
     */
    public static String percent(double p) {
        if (Double.isNaN(p)) return "—";
        if (p >= 1) return String.format(Locale.getDefault(), "%.1f%%", 100.0);
        double pc = p * 100;
        if (pc >= 99.95) return String.format(Locale.getDefault(), ">%.1f%%", 99.9);
        if (pc >= 0.1) return String.format(Locale.getDefault(), "%.1f%%", pc);
        if (pc < 0.000001) return p <= 0 ? String.format(Locale.getDefault(), "%.1f%%", 0.0)
                : "<0.000001%";
        String plain = new BigDecimal(pc).round(new MathContext(2)).toPlainString();
        return plain + "%";
    }

    /** "1 in 16", "1 in 1,024", "1 in 1.1e15"; null when it is certain or impossible. */
    public static String oneIn(double p) {
        if (Double.isNaN(p) || p <= 0 || p >= 1) return null;
        double n = 1 / p;
        if (n < 1e12) {
            return "1 in " + NumberFormat.getIntegerInstance(Locale.getDefault()).format(Math.round(n));
        }
        return "1 in " + String.format(Locale.ROOT, "%.1e", n).replace("e+", "e");
    }
}
