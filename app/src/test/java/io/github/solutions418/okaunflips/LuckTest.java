package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import org.junit.Test;

public class LuckTest {
    @Test
    public void noFlips() {
        assertTrue(Double.isNaN(Luck.percentile(0, 0, 0, 0)));
        assertEquals("—", Luck.label(Double.NaN));
    }

    @Test
    public void singleCoinExact() {
        // One flip: won → P(below)=0.5 + half of P(tie)=0.25 → 75th.
        assertEquals(75, Luck.percentile(1, 1, 0, 0), 1e-9);
        assertEquals(25, Luck.percentile(1, 0, 0, 0), 1e-9);
        // Average luck is the 50th percentile.
        assertEquals(50, Luck.percentile(10, 5, 0, 0), 1e-9);
        // 10 of 10: 1 - 0.5 * 2^-10.
        assertEquals(100 * (1 - 0.5 / 1024), Luck.percentile(10, 10, 0, 0), 1e-9);
    }

    @Test
    public void thumbFlipsExpectThreeQuarters() {
        // One thumb flip won: P(below)=0.25 + 0.5*0.75 → 62.5.
        assertEquals(62.5, Luck.percentile(0, 0, 1, 1), 1e-9);
        // Winning 3 of 4 thumb flips is average-ish, far less lucky than 3 of 4 single flips.
        assertTrue(Luck.percentile(0, 0, 4, 3) < Luck.percentile(4, 3, 0, 0));
    }

    @Test
    public void mixedIsConvolution() {
        // 1 single + 1 thumb, 1 win. P(0)=0.5*0.25=0.125, P(1)=0.5*0.25+0.5*0.75=0.5.
        assertEquals(100 * (0.125 + 0.25), Luck.percentile(1, 1, 1, 0), 1e-9);
    }

    @Test
    public void largeGamesStaySane() {
        assertEquals(50, Luck.percentile(2000, 1000, 0, 0), 1.0);
        assertEquals(50, Luck.percentile(4000, 2000, 0, 0), 1.0); // normal approximation
        assertTrue(Luck.percentile(4000, 2200, 0, 0) > 99.9);
    }

    @Test
    public void labels() {
        assertEquals("1st", Luck.label(1.2));
        assertEquals("2nd", Luck.label(2));
        assertEquals("3rd", Luck.label(3));
        assertEquals("11th", Luck.label(11));
        assertEquals("12th", Luck.label(12));
        assertEquals("22nd", Luck.label(22));
        assertEquals("73rd", Luck.label(73));
        assertEquals("<1st", Luck.label(0.3));
        assertEquals(">99th", Luck.label(99.7));
    }
}
