package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.SettleUpCalculator.Transfer;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SettleUpCalculatorTest {

    /** Apply transfers to balances and assert everyone ends at zero. */
    private boolean settles(Map<String, Long> balances, List<Transfer> transfers) {
        Map<String, Long> b = new HashMap<>(balances);
        for (Transfer t : transfers) {
            b.merge(t.from, t.amountMinor, Long::sum);
            b.merge(t.to, -t.amountMinor, Long::sum);
        }
        for (long v : b.values()) if (v != 0) return false;
        return true;
    }

    @Test
    public void emptyGroup_noTransfers() {
        assertTrue(SettleUpCalculator.settle(new HashMap<>()).isEmpty());
    }

    @Test
    public void singleMemberZero_noTransfers() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 0L);
        assertTrue(SettleUpCalculator.settle(m).isEmpty());
    }

    @Test
    public void allSquare_noTransfers() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 0L); m.put("B", 0L); m.put("C", 0L);
        assertTrue(SettleUpCalculator.settle(m).isEmpty());
    }

    @Test
    public void twoPeople_oneTransfer() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 5000L); m.put("B", -5000L);
        List<Transfer> t = SettleUpCalculator.settle(m);
        assertEquals(1, t.size());
        assertEquals("B", t.get(0).from);
        assertEquals("A", t.get(0).to);
        assertEquals(5000L, t.get(0).amountMinor);
        assertTrue(settles(m, t));
    }

    @Test
    public void threePeople_minimalAndSettles() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 20000L); m.put("B", -10000L); m.put("C", -10000L);
        List<Transfer> t = SettleUpCalculator.settle(m);
        assertEquals(2, t.size());
        assertTrue(settles(m, t));
    }

    @Test
    public void fourPeople_atMostNMinusOne() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 30000L); m.put("B", -5000L); m.put("C", -10000L); m.put("D", -15000L);
        List<Transfer> t = SettleUpCalculator.settle(m);
        assertTrue(t.size() <= 3);
        assertTrue(settles(m, t));
    }

    @Test
    public void fivePeople_twoCreditors_settles() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 10000L); m.put("B", 5000L);
        m.put("C", -3000L); m.put("D", -6000L); m.put("E", -6000L);
        List<Transfer> t = SettleUpCalculator.settle(m);
        assertTrue(t.size() <= 4);
        assertTrue(settles(m, t));
    }

    @Test
    public void sixPeople_settlesAndPositiveAmounts() {
        Map<String, Long> m = new HashMap<>();
        m.put("A", 12000L); m.put("B", 8000L); m.put("C", -2000L);
        m.put("D", -4000L); m.put("E", -6000L); m.put("F", -8000L);
        List<Transfer> t = SettleUpCalculator.settle(m);
        assertTrue(t.size() <= 5);
        assertTrue(settles(m, t));
        for (Transfer tr : t) assertTrue(tr.amountMinor > 0);
    }

    @Test
    public void netBalances_paidMinusOwed() {
        Map<String, Long> paid = new HashMap<>();
        paid.put("A", 30000L); paid.put("B", 0L);
        Map<String, Long> owed = new HashMap<>();
        owed.put("A", 15000L); owed.put("B", 15000L);
        Map<String, Long> net = SettleUpCalculator.netBalances(paid, owed);
        assertEquals(15000L, (long) net.get("A"));
        assertEquals(-15000L, (long) net.get("B"));
    }
}
