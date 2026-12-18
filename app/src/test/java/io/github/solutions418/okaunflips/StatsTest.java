package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import java.util.Properties;
import org.junit.Test;

public class StatsTest {
    @Test
    public void turnStatsRollIntoGameStatsOnce() {
        Game g = new Game(0);
        g.flipBatch(new Script("HHT"), 3);
        assertEquals(3, g.gameStats().flips);
        assertEquals(2, g.gameStats().wins);
        g.newTurn();
        assertEquals(0, g.turn().flips());
        assertEquals(2, g.turn().number);
        assertEquals(3, g.gameStats().flips); // carried, not doubled
        g.flipBatch(new Script("HT"), 2);
        assertEquals(5, g.gameStats().flips);
        assertEquals(3, g.gameStats().wins);
        g.newTurn();
        g.newTurn();
        assertEquals(5, g.gameStats().flips);
        assertEquals(4, g.turns().size());
    }

    @Test
    public void percent() {
        assertEquals("—", Stats.percent(0, 0));
        assertEquals("67%", Stats.percent(2, 3));
        assertEquals("100%", Stats.percent(4, 4));
    }

    @Test
    public void undoTakesBackOneAction() {
        Game g = new Game(0);
        assertFalse(g.canUndo());
        g.flipBatch(new Script("HH"), 2);
        g.autoStreak(new Script("HHHT"));
        assertEquals("4 flips", g.undoLabel());
        g.undo();
        assertEquals(2, g.turn().flips());
        assertEquals("2 flips", g.undoLabel());
        g.undo();
        assertEquals(0, g.turn().flips());
        assertFalse(g.canUndo());
    }

    @Test
    public void undoRestoresManualStreak() {
        Game g = new Game(0);
        Script s = new Script("HHT");
        g.manualFlip(s);
        g.manualFlip(s);
        g.manualFlip(s); // tails ends it
        assertTrue(g.streak().over);
        g.undo();
        assertFalse(g.streak().over);
        assertEquals(2, g.streak().wins);
        assertEquals(2, g.turn().flips());
    }

    @Test
    public void newTurnClearsUndoAndAdjustment() {
        Game g = new Game(0);
        g.flipBatch(new Script("H"), 1);
        g.okaunAdjust = 2;
        g.newTurn();
        assertFalse(g.canUndo());
        assertEquals(0, g.okaunAdjust);
    }

    @Test
    public void undoStackIsBounded() {
        Game g = new Game(0);
        Script s = new Script("H".repeat(Game.MAX_UNDO + 10));
        for (int i = 0; i < Game.MAX_UNDO + 10; i++) g.flipBatch(s, 1);
        assertEquals(Game.MAX_UNDO, g.undoLabels().size());
    }

    @Test
    public void saveAndRestoreMidGame() {
        Game g = new Game(1234);
        g.thumb = true;
        g.basePower = 3;
        g.baseToughness = 5;
        g.flipBatch(new Script("HHTT"), 2);
        g.newTurn();
        g.okaunAdjust = -1;
        g.manualFlip(new Script("HH"));
        g.manualContinue();
        g.manualFlip(new Script("TH")); // pending choice survives a restart
        g.flipBatch(new Script("HT"), 1); // and so does a batch waiting for choices

        Game r = Game.decode(g.encode());
        assertEquals(1234, r.startedAt);
        assertTrue(r.thumb);
        assertEquals(3, r.basePower);
        assertEquals(5, r.baseToughness);
        assertEquals(-1, r.okaunAdjust);
        assertEquals(2, r.turn().number);
        assertEquals(1, r.turn().flips());
        assertEquals(3, r.gameStats().flips);
        assertEquals(Flip.parse("TH"), r.streak().pending);
        assertEquals(1, r.streak().wins);
        assertTrue(r.canContinue() && r.canStop());
        assertNotNull(r.batch());
        assertEquals("[HT]", r.batch().flips.toString());
        assertEquals(g.undoLabels(), r.undoLabels());
        r.undo();
        assertEquals(0, r.turn().flips());
    }

    @Test
    public void decodeIgnoresMissingUndo() {
        Properties p = new Game(5).encode();
        p.remove("undo.count");
        assertFalse(Game.decode(p).canUndo());
    }
}
