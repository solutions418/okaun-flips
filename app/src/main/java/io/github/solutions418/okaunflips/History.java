package io.github.solutions418.okaunflips;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Completed games, newest first. Saved as one line per game. */
public final class History {
    private final List<GameRecord> games = new ArrayList<>();

    public List<GameRecord> games() {
        return Collections.unmodifiableList(games);
    }

    public void add(GameRecord g) {
        games.add(0, g);
    }

    public GameRecord find(long startedAt) {
        for (GameRecord g : games) if (g.startedAt == startedAt) return g;
        return null;
    }

    public boolean delete(long startedAt) {
        return games.removeIf(g -> g.startedAt == startedAt);
    }

    public void write(Writer w) throws IOException {
        w.write("okaun-flips-history 1\n");
        for (GameRecord g : games) {
            w.write(g.encode());
            w.write('\n');
        }
        w.flush();
    }

    public static History read(Reader r) throws IOException {
        History h = new History();
        BufferedReader br = new BufferedReader(r);
        String line = br.readLine();
        if (line == null) return h;
        if (!line.startsWith("okaun-flips-history")) throw new IOException("Not a history file");
        while ((line = br.readLine()) != null) {
            if (!line.isEmpty()) h.games.add(GameRecord.decode(line));
        }
        return h;
    }
}
