package io.github.solutions418.okaunflips;

/** Validates a manual correction typed by the user. */
public final class Correction {
    private Correction() {
    }

    public static final int MAX = 100000;

    /** Error message, or null when flips/wins are acceptable. */
    public static String validate(String flips, String wins) {
        Integer f = parse(flips), w = parse(wins);
        if (f == null) return "Flips must be a whole number, 0 or more";
        if (w == null) return "Wins must be a whole number, 0 or more";
        if (w > f) return "Wins can't be more than flips";
        return null;
    }

    /** Non-negative integer up to MAX, or null. */
    public static Integer parse(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.isEmpty() || s.length() > 6) return null;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < '0' || s.charAt(i) > '9') return null;
        }
        int v = Integer.parseInt(s);
        return v <= MAX ? v : null;
    }
}
