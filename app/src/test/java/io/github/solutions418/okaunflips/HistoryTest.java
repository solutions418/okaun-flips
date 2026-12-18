package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import java.io.StringReader;
import java.io.StringWriter;
import org.junit.Test;

public class HistoryTest {
    private static GameRecord played(long start, String coins, int n) {
        Game g = new Game(start);
        g.flipBatch(new Script(coins), n);
        g.newTurn();
        return g.finish(start + 60_000);
    }

    @Test
    public void finishCapturesAllTurns() {
        Game g = new Game(100);
        g.flipBatch(new Script("HHT"), 3);
        g.newTurn();
        g.thumb = true;
        g.flipBatch(new Script("HHTT"), 2);
        GameRecord r = g.finish(200);
        assertEquals(100, r.startedAt);
        assertEquals(200, r.endedAt);
        assertEquals(2, r.turns.size());
        assertEquals(5, r.stats.flips);
        assertEquals(3, r.stats.wins);
        assertEquals(2, r.stats.thumbFlips);
        assertEquals("60%", r.stats.percent());
    }

    @Test
    public void saveLoadRoundTrip() throws Exception {
        History h = new History();
        h.add(played(1000, "HHT", 3));
        h.add(played(2000, "THHTH", 5));
        StringWriter w = new StringWriter();
        h.write(w);

        History r = History.read(new StringReader(w.toString()));
        assertEquals(2, r.games().size());
        assertEquals(2000, r.games().get(0).startedAt); // newest first
        assertEquals(5, r.games().get(0).stats.flips);
        assertEquals(3, r.games().get(0).stats.wins);
        assertEquals(1000, r.games().get(1).startedAt);
        assertEquals(3, r.games().get(1).stats.coins);
        assertEquals(2, r.games().get(1).stats.heads);
    }

    @Test
    public void deleteOne() {
        History h = new History();
        h.add(played(1000, "H", 1));
        h.add(played(2000, "T", 1));
        assertTrue(h.delete(1000));
        assertFalse(h.delete(1000));
        assertEquals(1, h.games().size());
        assertNull(h.find(1000));
        assertNotNull(h.find(2000));
    }

    @Test
    public void emptyFile() throws Exception {
        assertTrue(History.read(new StringReader("")).games().isEmpty());
    }
}
