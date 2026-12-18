package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import java.math.BigInteger;
import java.util.Locale;
import org.junit.Test;

public class OkaunTest {
    @Test
    public void doublesPerWin() {
        assertEquals(BigInteger.valueOf(4), Okaun.pt(4, 0));
        assertEquals(BigInteger.valueOf(8), Okaun.pt(4, 1));
        assertEquals(BigInteger.valueOf(4096), Okaun.pt(4, 10));
        assertEquals(BigInteger.valueOf(3L << 40), Okaun.pt(3, 40));
        assertEquals(BigInteger.ZERO, Okaun.pt(0, 5));
        assertEquals(BigInteger.valueOf(4).shiftLeft(200), Okaun.pt(4, 200)); // no overflow
        assertThrows(IllegalArgumentException.class, () -> Okaun.pt(-1, 0));
    }

    @Test
    public void doublingsUseTurnWinsPlusAdjustment() {
        assertEquals(3, Okaun.doublings(3, 0));
        assertEquals(5, Okaun.doublings(3, 2));
        assertEquals(1, Okaun.doublings(3, -2));
        assertEquals(0, Okaun.doublings(1, -4));
    }

    @Test
    public void format() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.US);
        try {
            assertEquals("1,048,576", Okaun.format(Okaun.pt(1, 20)));
            assertEquals("4/4", Okaun.formatPt(4, 4, 0));
            assertEquals("32/48", Okaun.formatPt(4, 6, 3));
            assertEquals("1.12e15", Okaun.format(Okaun.pt(1, 50)));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    public void gameTracksTurnWinsAndResetsOnNewTurn() {
        Game g = new Game(0);
        assertEquals("4/4", g.okaunPt());
        g.autoStreak(new Script("HHHT"));
        assertEquals("32/32", g.okaunPt());
        g.okaunAdjust = 1; // manual change: Okaun only
        assertEquals("64/64", g.okaunPt());
        assertEquals(3, g.turn().wins());
        g.basePower = 3;
        assertEquals("48/64", g.okaunPt());
        g.newTurn();
        assertEquals("3/4", g.okaunPt());
    }
}
