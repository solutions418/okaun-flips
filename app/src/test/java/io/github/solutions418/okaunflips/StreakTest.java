package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

public class StreakTest {
    @Test
    public void autoNoThumbStopsOnFirstTails() {
        Game g = new Game(0);
        List<Flip> flips = g.autoStreak(new Script("HHHT"));
        assertEquals("[H, H, H, T]", flips.toString());
        assertEquals(4, g.turn().flips());
        assertEquals(3, g.turn().wins());
        assertEquals(0, g.turn().thumbFlips);
    }

    @Test
    public void autoNoThumbImmediateLoss() {
        Game g = new Game(0);
        assertEquals(1, g.autoStreak(new Script("T")).size());
        assertEquals(1, g.turn().flips());
        assertEquals(0, g.turn().wins());
    }

    @Test
    public void autoThumbEndsOnlyOnDoubleTails() {
        Game g = new Game(0);
        g.thumb = true;
        Script s = new Script("HT TH HH TT HH");
        List<Flip> flips = g.autoStreak(s);
        assertEquals("[HT, TH, HH, TT]", flips.toString());
        assertEquals(8, s.used()); // two coins per flip, still one flip each
        assertEquals(4, g.turn().flips());
        assertEquals(3, g.turn().wins());
        assertEquals(4, g.turn().thumbFlips);
    }

    @Test
    public void manualNoThumbStopsAfterTails() {
        Game g = new Game(0);
        Script s = new Script("HHTH");
        g.manualFlip(s);
        g.manualFlip(s);
        assertFalse(g.streak().over);
        assertEquals(2, g.streak().wins);
        g.manualFlip(s);
        assertTrue(g.streak().over);
        assertEquals(2, g.streak().wins);
        assertFalse(g.streak().lastWon);
        assertEquals(3, g.turn().flips());
        assertEquals(2, g.turn().wins());
        // Flipping again starts a fresh streak.
        g.manualFlip(s);
        assertFalse(g.streak().over);
        assertEquals(1, g.streak().wins);
        assertEquals(4, g.turn().flips());
    }

    @Test
    public void manualThumbHeadsHeadsOffersContinueOnly() {
        Game g = new Game(0);
        g.thumb = true;
        g.manualFlip(new Script("HH"));
        assertEquals(0, g.turn().flips()); // nothing recorded until the player chooses
        assertTrue(g.canContinue());
        assertFalse(g.canStop());
        assertThrows(IllegalStateException.class, g::manualStop);
        g.manualContinue();
        assertEquals(1, g.turn().flips());
        assertEquals(1, g.turn().wins());
        assertEquals(1, g.streak().wins);
        assertFalse(g.streak().over);
        assertFalse(g.canContinue());
        assertFalse(g.canStop());
    }

    @Test
    public void manualThumbTailsTailsOffersStopOnly() {
        Game g = new Game(0);
        g.thumb = true;
        g.manualFlip(new Script("TT"));
        assertFalse(g.canContinue());
        assertTrue(g.canStop());
        assertThrows(IllegalStateException.class, g::manualContinue);
        g.manualStop();
        assertTrue(g.streak().over);
        assertEquals(1, g.turn().flips());
        assertEquals(0, g.turn().wins());
    }

    @Test
    public void manualThumbMixedOffersBoth() {
        for (String coins : new String[]{"HT", "TH"}) {
            Game g = new Game(0);
            g.thumb = true;
            g.manualFlip(new Script(coins));
            assertTrue(g.canContinue());
            assertTrue(g.canStop());
            g.manualContinue(); // continuing counts as a win
            assertEquals(1, g.turn().wins());

            g.manualFlip(new Script(coins));
            g.manualStop(); // stopping counts as a loss and ends the streak
            assertEquals(2, g.turn().flips());
            assertEquals(1, g.turn().wins());
            assertTrue(g.streak().over);
        }
    }

    @Test
    public void manualThumbMustChooseBeforeFlippingAgain() {
        Game g = new Game(0);
        g.thumb = true;
        Script s = new Script("HTHH");
        g.manualFlip(s);
        assertThrows(IllegalStateException.class, () -> g.manualFlip(s));
    }

    @Test
    public void flipNRecordsImmediatelyWithoutThumb() {
        Game g = new Game(0);
        Game.Batch b = g.flipBatch(new Script("HTHHT"), 5);
        assertTrue(b.recorded);
        assertNull(g.batch());
        assertEquals(5, g.turn().flips());
        assertEquals(3, g.turn().wins());
        assertThrows(IllegalArgumentException.class, () -> g.flipBatch(new Script("H"), 0));
        assertThrows(IllegalArgumentException.class, () -> g.flipBatch(new Script("H"), 6));
    }

    @Test
    public void flipNThumbWaitsForChoicesWhenMixed() {
        Game g = new Game(0);
        g.thumb = true;
        Game.Batch b = g.flipBatch(new Script("HH HT TT"), 3);
        assertFalse(b.recorded);
        assertSame(b, g.batch());
        assertEquals(0, g.turn().flips());
        assertEquals("[true, true, false]", b.won.toString()); // mixed defaults to win
        assertThrows(IllegalArgumentException.class, () -> g.setChoice(0, false)); // HH can't lose
        assertThrows(IllegalArgumentException.class, () -> g.setChoice(2, true)); // TT can't win
        g.setChoice(1, false);
        g.commitBatch();
        assertNull(g.batch());
        assertEquals(3, g.turn().flips());
        assertEquals(1, g.turn().wins());
        assertEquals(3, g.turn().thumbFlips);
    }

    @Test
    public void flipNThumbWithoutMixedRecordsImmediately() {
        Game g = new Game(0);
        g.thumb = true;
        Game.Batch b = g.flipBatch(new Script("HH TT"), 2);
        assertTrue(b.recorded);
        assertEquals(2, g.turn().flips());
        assertEquals(1, g.turn().wins());
    }

    @Test
    public void streakChanceUsesHalfAndThreeQuarters() {
        Game g = new Game(0);
        Script s = new Script("HH HH HT");
        g.manualFlip(s);
        g.manualFlip(s);
        assertEquals(0.25, g.streak().chance(), 1e-12);
        g.thumb = true;
        g.manualFlip(s);
        g.manualContinue();
        g.manualFlip(s);
        g.manualContinue();
        assertEquals(4, g.streak().wins);
        assertEquals(2, g.streak().thumbWins);
        assertEquals(0.25 * 0.75 * 0.75, g.streak().chance(), 1e-12);
        g.undo();
        assertEquals(1, g.streak().thumbWins);
    }
}
