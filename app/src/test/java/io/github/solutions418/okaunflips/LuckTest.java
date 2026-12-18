package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import java.util.Locale;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class LuckTest {
    private final Locale saved = Locale.getDefault();

    @Before
    public void us() {
        Locale.setDefault(Locale.US);
    }

    @After
    public void restore() {
        Locale.setDefault(saved);
    }

    @Test
    public void atLeastExact() {
        assertTrue(Double.isNaN(Luck.atLeast(0, 0)));
        assertEquals(1, Luck.atLeast(5, 0), 0);
        assertEquals(0.5, Luck.atLeast(1, 1), 1e-12);
        assertEquals(0.75, Luck.atLeast(2, 1), 1e-12);
        assertEquals(0.25, Luck.atLeast(2, 2), 1e-12);
        assertEquals(1.0 / 1024, Luck.atLeast(10, 10), 1e-15);
        assertEquals(386.0 / 1024, Luck.atLeast(10, 6), 1e-12); // C(10,6..10)=210+120+45+10+1
        assertEquals(0, Luck.atLeast(3, 4), 0);
    }

    @Test
    public void atLeastLarge() {
        assertEquals(0.5 + 0.5 * Luck.atLeast(2000, 1000) - 0.5 * Luck.atLeast(2000, 1001),
                Luck.atLeast(2000, 1000), 0.02);
        assertTrue(Luck.atLeast(100000, 50000) > 0.5);
        assertTrue(Luck.atLeast(100000, 51000) < 1e-9);
        assertEquals(1, Luck.atLeast(100000, 49000), 1e-9);
    }

    @Test
    public void streakChance() {
        assertEquals(1, Luck.streak(0, 0), 0);
        assertEquals(0.0625, Luck.streak(4, 0), 1e-15);
        assertEquals(0.75 * 0.75 * 0.75, Luck.streak(0, 3), 1e-15);
        assertEquals(0.5 * 0.75, Luck.streak(1, 1), 1e-15);
    }

    @Test
    public void percentFormat() {
        assertEquals("—", Luck.percent(Double.NaN));
        assertEquals("100.0%", Luck.percent(1));
        assertEquals("37.7%", Luck.percent(386.0 / 1024));
        assertEquals("6.3%", Luck.percent(0.0625));
        assertEquals(">99.9%", Luck.percent(0.99996));
        assertEquals("0.098%", Luck.percent(1.0 / 1024));
        assertEquals("0.0034%", Luck.percent(0.0000336));
        assertEquals("<0.000001%", Luck.percent(1e-12));
        assertEquals("0.0%", Luck.percent(0));
        assertEquals("1 in 16", Luck.oneIn(0.0625));
        assertEquals("1 in 1,024", Luck.oneIn(1.0 / 1024));
        assertEquals("1 in 1.1e15", Luck.oneIn(Math.pow(0.5, 50)));
        assertNull(Luck.oneIn(1));
    }
}
