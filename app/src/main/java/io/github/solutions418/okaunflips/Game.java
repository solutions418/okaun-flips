package io.github.solutions418.okaunflips;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;

/**
 * The game in progress: completed turns, the current turn, Okaun's base and adjustment, the
 * Krark's Thumb toggle, the manual streak, an unresolved Flip-N batch and the undo stack
 * (flips, corrections and New turn can all be undone).
 * Game totals are always the sum of the turns, so turn stats are never counted twice.
 * No Android code here, so it is unit-tested on the JVM.
 */
public final class Game {
    public static final int MAX_UNDO = 50;
    /** Safety stop for auto streaks (a thumb streak this long is about 1 in 10^1249). */
    public static final int MAX_STREAK = 10000;
    public static final int MAX_N = 5;

    public long startedAt;
    public boolean thumb;
    public int basePower = Okaun.DEFAULT_BASE, baseToughness = Okaun.DEFAULT_BASE;
    /** Manual change to the number of doublings Okaun gets this turn (not to the stats). */
    public int okaunAdjust;
    private final List<Turn> completed = new ArrayList<>();
    private Turn turn = new Turn(1);
    private Streak streak = new Streak();
    private Batch batch;
    private final Deque<Snapshot> undo = new ArrayDeque<>();

    public Game(long startedAt) {
        this.startedAt = startedAt;
    }

    // ---- reading ----

    public Turn turn() {
        return turn;
    }

    public List<Turn> turns() {
        List<Turn> all = new ArrayList<>(completed);
        all.add(turn);
        return Collections.unmodifiableList(all);
    }

    public Stats gameStats() {
        return new Stats(turns());
    }

    public int doublings() {
        return Okaun.doublings(turn.wins(), okaunAdjust);
    }

    public String okaunPt() {
        return Okaun.formatPt(basePower, baseToughness, doublings());
    }

    public Streak streak() {
        return streak;
    }

    /** Flip-N results waiting for the player's win/loss choices, or null. */
    public Batch batch() {
        return batch;
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    /** Describes what Undo would take back, e.g. "6 flips". */
    public String undoLabel() {
        return undo.isEmpty() ? null : undo.peek().label;
    }

    // ---- flip streak, auto ----

    /**
     * Flips until the first loss. With the thumb, each flip is two coins and is a win if either
     * is heads, so the streak only ends on tails + tails. Records every flip.
     */
    public List<Flip> autoStreak(Coin coin) {
        List<Flip> flips = new ArrayList<>();
        while (flips.size() < MAX_STREAK) {
            Flip f = Flip.toss(coin, thumb);
            flips.add(f);
            if (!f.canWin()) break;
        }
        push(count(flips.size()));
        for (Flip f : flips) turn.add(f, f.canWin());
        return flips;
    }

    // ---- flip streak, manual ----

    /**
     * Flips once. Without the thumb the result is recorded at once (tails ends the streak). With
     * the thumb both coins are shown and the player must then {@link #manualContinue()} or
     * {@link #manualStop()}, whichever the coins allow.
     */
    public Flip manualFlip(Coin coin) {
        if (streak.pending != null) throw new IllegalStateException("Choose continue or stop first");
        if (streak.over) streak = new Streak();
        Flip f = Flip.toss(coin, thumb);
        streak.last = f;
        if (f.thumb) {
            streak.pending = f;
        } else {
            resolveManual(f, f.canWin());
        }
        return f;
    }

    /** Continue is possible only if at least one coin is heads. */
    public boolean canContinue() {
        return streak.pending != null && streak.pending.canWin();
    }

    /** Stop is possible only if at least one coin is tails. */
    public boolean canStop() {
        return streak.pending != null && streak.pending.canLose();
    }

    /** Keeps a heads: the flip is a win and the streak goes on. */
    public void manualContinue() {
        if (!canContinue()) throw new IllegalStateException("No heads to keep");
        resolveManual(streak.pending, true);
    }

    /** Keeps a tails: the flip is a loss and the streak ends. */
    public void manualStop() {
        if (!canStop()) throw new IllegalStateException("No tails to keep");
        resolveManual(streak.pending, false);
    }

    private void resolveManual(Flip f, boolean won) {
        push("1 flip");
        turn.add(f, won);
        streak.pending = null;
        streak.last = f;
        streak.lastWon = won;
        if (won) {
            streak.wins++;
            if (f.thumb) streak.thumbWins++;
        } else {
            streak.over = true;
        }
    }

    // ---- flip N ----

    /**
     * Flips n (1–5) at once. Results are recorded at once unless the thumb produced heads and
     * tails on some flip; then the batch waits for {@link #setChoice} / {@link #commitBatch()}.
     */
    public Batch flipBatch(Coin coin, int n) {
        if (n < 1 || n > MAX_N) throw new IllegalArgumentException("n must be 1–5");
        if (batch != null) throw new IllegalStateException("Record the last flips first");
        Batch b = new Batch();
        for (int i = 0; i < n; i++) {
            Flip f = Flip.toss(coin, thumb);
            b.flips.add(f);
            b.won.add(f.canWin());
        }
        if (b.needsChoice()) {
            batch = b;
        } else {
            record(b);
        }
        return b;
    }

    /** Chooses win or loss for a flip that shows heads and tails. */
    public void setChoice(int index, boolean won) {
        if (batch == null) throw new IllegalStateException("Nothing to choose");
        Flip f = batch.flips.get(index);
        if (won ? !f.canWin() : !f.canLose()) throw new IllegalArgumentException("Not possible");
        batch.won.set(index, won);
    }

    public void commitBatch() {
        if (batch == null) throw new IllegalStateException("Nothing to record");
        record(batch);
        batch = null;
    }

    private void record(Batch b) {
        b.recorded = true;
        push(count(b.flips.size()));
        for (int i = 0; i < b.flips.size(); i++) turn.add(b.flips.get(i), b.won.get(i));
    }

    // ---- corrections, undo, turns ----

    /** Sets this turn's flips done / won. Game totals change by the difference. */
    public void correctTurn(int flips, int wins) {
        if (flips < 0 || wins < 0 || wins > flips) throw new IllegalArgumentException();
        if (flips == turn.flips() && wins == turn.wins()) return;
        push("correction");
        turn.correct(flips, wins, thumb);
    }

    public void undo() {
        Snapshot s = undo.pop();
        if (s.newTurn) {
            completed.remove(completed.size() - 1);
            okaunAdjust = s.okaunAdjust;
            batch = s.batch;
        }
        turn = s.turn;
        streak = s.streak;
    }

    /** Ends this turn. Undo brings it back, with its streak and Okaun adjustment. */
    public void newTurn() {
        Snapshot s = new Snapshot("new turn", turn.copy(), streak.copy());
        s.newTurn = true;
        s.okaunAdjust = okaunAdjust;
        s.batch = batch;
        undo.push(s);
        while (undo.size() > MAX_UNDO) undo.removeLast();
        completed.add(turn);
        turn = new Turn(turn.number + 1);
        okaunAdjust = 0;
        streak = new Streak();
        batch = null;
    }

    /** The finished game, for history. */
    public GameRecord finish(long endedAt) {
        return new GameRecord(startedAt, endedAt, turns());
    }

    private void push(String label) {
        undo.push(new Snapshot(label, turn.copy(), streak.copy()));
        while (undo.size() > MAX_UNDO) undo.removeLast();
    }

    private static String count(int n) {
        return n == 1 ? "1 flip" : n + " flips";
    }

    // ---- state types ----

    /** The manual flip streak. */
    public static final class Streak {
        public int wins;
        /** How many of the wins were Krark's Thumb flips (for the streak's chance). */
        public int thumbWins;
        public boolean over;
        /** Two coins waiting for continue / stop, or null. */
        public Flip pending;
        /** Most recent flip shown, and whether it was kept as a win. */
        public Flip last;
        public boolean lastWon;

        Streak copy() {
            Streak s = new Streak();
            s.wins = wins;
            s.thumbWins = thumbWins;
            s.over = over;
            s.pending = pending;
            s.last = last;
            s.lastWon = lastWon;
            return s;
        }

        /** Chance of winning this many in a row with these coins. */
        public double chance() {
            return Luck.streak(wins - thumbWins, thumbWins);
        }

        String encode() {
            return wins + "," + over + "," + code(pending) + "," + code(last) + "," + lastWon
                    + "," + thumbWins;
        }

        static Streak decode(String s) {
            String[] p = s.split(",", -1);
            Streak st = new Streak();
            st.wins = Integer.parseInt(p[0]);
            st.over = Boolean.parseBoolean(p[1]);
            st.pending = p[2].isEmpty() ? null : Flip.parse(p[2]);
            st.last = p[3].isEmpty() ? null : Flip.parse(p[3]);
            st.lastWon = Boolean.parseBoolean(p[4]);
            if (p.length > 5) st.thumbWins = Integer.parseInt(p[5]);
            return st;
        }

        private static String code(Flip f) {
            return f == null ? "" : f.code();
        }
    }

    /** One Flip-N action: the flips and whether each is kept as a win. */
    public static final class Batch {
        public final List<Flip> flips = new ArrayList<>();
        public final List<Boolean> won = new ArrayList<>();
        /** True once the results are in the stats. */
        public boolean recorded;

        public boolean needsChoice() {
            for (Flip f : flips) if (f.mixed()) return true;
            return false;
        }

        public int wins() {
            int w = 0;
            for (boolean b : won) if (b) w++;
            return w;
        }

        String encode() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < flips.size(); i++) {
                if (i > 0) sb.append(';');
                sb.append(flips.get(i).code()).append(won.get(i) ? "+" : "-");
            }
            return sb.toString();
        }

        static Batch decode(String s) {
            Batch b = new Batch();
            for (String item : s.split(";")) {
                b.flips.add(Flip.parse(item.substring(0, item.length() - 1)));
                b.won.add(item.endsWith("+"));
            }
            return b;
        }
    }

    private static final class Snapshot {
        final String label;
        final Turn turn;
        final Streak streak;
        /** Set for a New turn: what else to put back. */
        boolean newTurn;
        int okaunAdjust;
        Batch batch;

        Snapshot(String label, Turn turn, Streak streak) {
            this.label = label;
            this.turn = turn;
            this.streak = streak;
        }
    }

    // ---- saving ----

    public Properties encode() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("startedAt", Long.toString(startedAt));
        p.setProperty("thumb", Boolean.toString(thumb));
        p.setProperty("basePower", Integer.toString(basePower));
        p.setProperty("baseToughness", Integer.toString(baseToughness));
        p.setProperty("okaunAdjust", Integer.toString(okaunAdjust));
        p.setProperty("completed", GameRecord.encodeTurns(completed));
        p.setProperty("turn", turn.encode());
        p.setProperty("streak", streak.encode());
        if (batch != null) p.setProperty("batch", batch.encode());
        p.setProperty("undo.count", Integer.toString(undo.size()));
        int i = 0;
        for (Snapshot s : undo) {
            p.setProperty("undo." + i + ".label", s.label);
            p.setProperty("undo." + i + ".turn", s.turn.encode());
            p.setProperty("undo." + i + ".streak", s.streak.encode());
            if (s.newTurn) {
                p.setProperty("undo." + i + ".newTurn", "true");
                p.setProperty("undo." + i + ".okaunAdjust", Integer.toString(s.okaunAdjust));
                if (s.batch != null) p.setProperty("undo." + i + ".batch", s.batch.encode());
            }
            i++;
        }
        return p;
    }

    public static Game decode(Properties p) {
        Game g = new Game(Long.parseLong(p.getProperty("startedAt")));
        g.thumb = Boolean.parseBoolean(p.getProperty("thumb"));
        g.basePower = Integer.parseInt(p.getProperty("basePower"));
        g.baseToughness = Integer.parseInt(p.getProperty("baseToughness"));
        g.okaunAdjust = Integer.parseInt(p.getProperty("okaunAdjust"));
        g.completed.addAll(GameRecord.decodeTurns(p.getProperty("completed")));
        g.turn = Turn.decode(p.getProperty("turn"));
        g.streak = Streak.decode(p.getProperty("streak"));
        String b = p.getProperty("batch");
        if (b != null) g.batch = Batch.decode(b);
        int n = Integer.parseInt(p.getProperty("undo.count", "0"));
        for (int i = 0; i < n; i++) {
            Snapshot s = new Snapshot(p.getProperty("undo." + i + ".label"),
                    Turn.decode(p.getProperty("undo." + i + ".turn")),
                    Streak.decode(p.getProperty("undo." + i + ".streak")));
            s.newTurn = Boolean.parseBoolean(p.getProperty("undo." + i + ".newTurn"));
            s.okaunAdjust = Integer.parseInt(p.getProperty("undo." + i + ".okaunAdjust", "0"));
            String b2 = p.getProperty("undo." + i + ".batch");
            if (b2 != null) s.batch = Batch.decode(b2);
            g.undo.addLast(s);
        }
        return g;
    }

    /** For tests: the undo labels, newest first. */
    List<String> undoLabels() {
        List<String> l = new ArrayList<>();
        for (Iterator<Snapshot> it = undo.iterator(); it.hasNext(); ) l.add(it.next().label);
        return l;
    }
}
