package io.github.solutions418.okaunflips;

import static org.junit.Assert.*;

import org.junit.Test;

public class FlipTest {
    @Test
    public void singleCoin() {
        Flip h = Flip.single(true), t = Flip.single(false);
        assertTrue(h.canWin());
        assertFalse(h.canLose());
        assertFalse(t.canWin());
        assertTrue(t.canLose());
        assertFalse(h.mixed());
        assertFalse(t.mixed());
    }

    @Test
    public void thumbOptions() {
        // HH: continue only. TT: stop only. HT / TH: both.
        Flip hh = Flip.parse("HH"), tt = Flip.parse("TT"), ht = Flip.parse("HT"), th = Flip.parse("TH");
        assertTrue(hh.canWin());
        assertFalse(hh.canLose());
        assertFalse(tt.canWin());
        assertTrue(tt.canLose());
        assertTrue(ht.canWin() && ht.canLose() && ht.mixed());
        assertTrue(th.canWin() && th.canLose() && th.mixed());
    }

    @Test
    public void tossUsesOneOrTwoCoins() {
        Script s = new Script("HTH");
        assertEquals("H", Flip.toss(s, false).code());
        assertEquals("TH", Flip.toss(s, true).code());
        assertEquals(3, s.used());
    }

    @Test
    public void codeRoundTrip() {
        for (String c : new String[]{"H", "T", "HH", "HT", "TH", "TT"}) {
            assertEquals(c, Flip.parse(c).code());
        }
    }

    /** Fair coin: 200,000 tosses land within 5 standard deviations of 50%. */
    @Test
    public void fairCoinIsFiftyFifty() {
        int n = 200_000, heads = 0;
        for (int i = 0; i < n; i++) if (Coin.FAIR.heads()) heads++;
        double sd = Math.sqrt(n * 0.25);
        assertTrue("heads=" + heads, Math.abs(heads - n / 2.0) < 5 * sd);
    }
}
