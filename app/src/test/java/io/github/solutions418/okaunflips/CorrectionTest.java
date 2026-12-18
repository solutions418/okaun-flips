package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import org.junit.Test;

public class CorrectionTest {
    @Test
    public void validation() {
        assertNull(Correction.validate("5", "3"));
        assertNull(Correction.validate("0", "0"));
        assertNull(Correction.validate(" 4 ", "4"));
        assertEquals("Wins can't be more than flips", Correction.validate("2", "3"));
        assertNotNull(Correction.validate("-1", "0"));
        assertNotNull(Correction.validate("1.5", "0"));
        assertNotNull(Correction.validate("", "0"));
        assertNotNull(Correction.validate("3", "x"));
        assertNotNull(Correction.validate("9999999", "0"));
    }

    @Test
    public void editUpdatesGameTotalsByTheDifference() {
        Game g = new Game(0);
        g.flipBatch(new Script("HHT"), 3);
        g.newTurn();
        g.flipBatch(new Script("HHHHT"), 5); // turn: 5 flips, 4 won; game: 8, 6
        g.correctTurn(3, 2);
        assertEquals(3, g.turn().flips());
        assertEquals(2, g.turn().wins());
        assertEquals(6, g.gameStats().flips);
        assertEquals(4, g.gameStats().wins);
        g.correctTurn(7, 7);
        assertEquals(10, g.gameStats().flips);
        assertEquals(9, g.gameStats().wins);
        g.undo();
        assertEquals(3, g.turn().flips());
    }

    @Test
    public void editRejectsBadValues() {
        Game g = new Game(0);
        assertThrows(IllegalArgumentException.class, () -> g.correctTurn(2, 3));
        assertThrows(IllegalArgumentException.class, () -> g.correctTurn(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> g.correctTurn(1, -1));
    }

    @Test
    public void editChangesOkaunImmediately() {
        Game g = new Game(0);
        g.flipBatch(new Script("HH"), 2);
        assertEquals("16/16", g.okaunPt());
        g.correctTurn(2, 1);
        assertEquals("8/8", g.okaunPt());
    }

    @Test
    public void noChangeIsNotAnUndoStep() {
        Game g = new Game(0);
        g.flipBatch(new Script("H"), 1);
        g.correctTurn(1, 1);
        assertEquals("1 flip", g.undoLabel());
    }

    @Test
    public void splitBetweenThumbAndSingle() {
        // Removals come from the selected kind first, then the other; additions go to it.
        Turn t = new Turn(1, 4, 2, 2, 2); // single 4/2, thumb 2/2
        t.correct(4, 2, true); // remove 2 wins (thumb first) and 0 losses
        assertEquals(0, t.thumbWins);
        assertEquals(0, t.thumbFlips);
        assertEquals(4, t.singleFlips);
        assertEquals(2, t.singleWins);

        t = new Turn(1, 4, 2, 2, 2);
        t.correct(3, 1, true); // remove 3 wins: 2 thumb + 1 single; remove 0 of 2 losses... 
        assertEquals(3, t.flips());
        assertEquals(1, t.wins());
        assertEquals(0, t.thumbFlips);
        assertEquals(1, t.singleWins);

        t = new Turn(1, 1, 1, 0, 0);
        t.correct(3, 2, true); // add 1 win and 1 loss as thumb flips
        assertEquals(1, t.singleFlips);
        assertEquals(2, t.thumbFlips);
        assertEquals(1, t.thumbWins);
    }
}
