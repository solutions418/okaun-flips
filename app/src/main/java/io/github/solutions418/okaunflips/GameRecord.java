package io.github.solutions418.okaunflips;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A finished game in history. */
public final class GameRecord {
    public final long startedAt, endedAt;
    public final List<Turn> turns;
    public final Stats stats;

    public GameRecord(long startedAt, long endedAt, List<Turn> turns) {
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        List<Turn> copy = new ArrayList<>();
        for (Turn t : turns) copy.add(t.copy());
        this.turns = Collections.unmodifiableList(copy);
        this.stats = new Stats(this.turns);
    }

    /** One line: startedAt|endedAt|turn;turn;… */
    public String encode() {
        return startedAt + "|" + endedAt + "|" + encodeTurns(turns);
    }

    public static GameRecord decode(String line) {
        String[] p = line.split("\\|", -1);
        return new GameRecord(Long.parseLong(p[0]), Long.parseLong(p[1]), decodeTurns(p[2]));
    }

    static String encodeTurns(List<Turn> turns) {
        StringBuilder sb = new StringBuilder();
        for (Turn t : turns) {
            if (sb.length() > 0) sb.append(';');
            sb.append(t.encode());
        }
        return sb.toString();
    }

    static List<Turn> decodeTurns(String s) {
        List<Turn> list = new ArrayList<>();
        if (s == null || s.isEmpty()) return list;
        for (String t : s.split(";")) list.add(Turn.decode(t));
        return list;
    }
}
