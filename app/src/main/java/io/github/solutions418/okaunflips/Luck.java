package io.github.solutions418.okaunflips;

/**
 * How lucky a set of flips was: the percentile of the wins among everyone who made the same
 * flips. A single-coin flip is won with probability 1/2, a Krark's Thumb flip with 3/4. Uses the
 * mid-percentile (half of the exact-tie probability counts as "below"), so exactly average
 * luck is the 50th percentile.
 */
public final class Luck {
    private Luck() {
    }

    /** Percentile 0–100, or NaN with no flips. */
    public static double percentile(int singleFlips, int singleWins, int thumbFlips, int thumbWins) {
        int n = singleFlips + thumbFlips;
        if (n == 0) return Double.NaN;
        int k = singleWins + thumbWins;
        if (n > 3000) return normal(singleFlips, thumbFlips, k);
        double[] p = new double[n + 1];
        p[0] = 1;
        int size = 0;
        size = convolve(p, size, singleFlips, 0.5);
        convolve(p, size, thumbFlips, 0.75);
        double below = 0;
        for (int i = 0; i < k; i++) below += p[i];
        return clamp(100 * (below + 0.5 * p[k]));
    }

    /** Adds {@code count} Bernoulli(q) trials to the distribution p[0..size]. */
    private static int convolve(double[] p, int size, int count, double q) {
        for (int t = 0; t < count; t++) {
            size++;
            p[size] = p[size - 1] * q;
            for (int i = size - 1; i > 0; i--) p[i] = p[i] * (1 - q) + p[i - 1] * q;
            p[0] *= (1 - q);
        }
        return size;
    }

    private static double normal(int singleFlips, int thumbFlips, int k) {
        double mean = singleFlips * 0.5 + thumbFlips * 0.75;
        double var = singleFlips * 0.25 + thumbFlips * 0.1875;
        return clamp(100 * phi((k - mean) / Math.sqrt(var)));
    }

    private static double phi(double z) {
        return 0.5 * erfc(-z / Math.sqrt(2));
    }

    /** Complementary error function (Numerical Recipes, |error| < 1.2e-7). */
    private static double erfc(double x) {
        double z = Math.abs(x);
        double t = 1 / (1 + 0.5 * z);
        double r = t * Math.exp(-z * z - 1.26551223 + t * (1.00002368 + t * (0.37409196
                + t * (0.09678418 + t * (-0.18628806 + t * (0.27886807 + t * (-1.13520398
                + t * (1.48851587 + t * (-0.82215223 + t * 0.17087277)))))))));
        return x >= 0 ? r : 2 - r;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(100, v));
    }

    /** "73rd", "<1st", ">99th", or "—" for no flips. */
    public static String label(double percentile) {
        if (Double.isNaN(percentile)) return "—";
        long r = Math.round(percentile);
        if (r < 1) return "<1st";
        if (r > 99) return ">99th";
        return ordinal(r);
    }

    static String ordinal(long n) {
        long mod100 = n % 100;
        String suffix;
        if (mod100 >= 11 && mod100 <= 13) suffix = "th";
        else if (n % 10 == 1) suffix = "st";
        else if (n % 10 == 2) suffix = "nd";
        else if (n % 10 == 3) suffix = "rd";
        else suffix = "th";
        return n + suffix;
    }
}
