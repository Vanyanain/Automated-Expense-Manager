package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.SubscriptionDetector.Cadence;
import com.smartwallet.ml.SubscriptionDetector.Candidate;
import com.smartwallet.ml.SubscriptionDetector.Txn;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SubscriptionDetectorTest {

    private static final long DAY = 24L * 60 * 60 * 1000;

    private long daysAgo(int d) {
        return System.currentTimeMillis() - (long) d * DAY;
    }

    @Test
    public void monthlySubscription_detected() {
        List<Txn> h = new ArrayList<>();
        for (int i = 0; i < 6; i++) h.add(new Txn("Netflix", 64900, daysAgo(150 - i * 30)));
        List<Candidate> c = SubscriptionDetector.detect(h, 3);
        assertEquals(1, c.size());
        assertEquals(Cadence.MONTHLY, c.get(0).cadence);
        assertEquals(64900, c.get(0).typicalAmountMinor);
        assertEquals(6, c.get(0).occurrences);
        assertTrue(c.get(0).confidence > 0.7);
    }

    @Test
    public void weeklySubscription_detected() {
        List<Txn> h = new ArrayList<>();
        for (int i = 0; i < 8; i++) h.add(new Txn("Gym Plan", 20000, daysAgo(56 - i * 7)));
        List<Candidate> c = SubscriptionDetector.detect(h, 3);
        assertEquals(1, c.size());
        assertEquals(Cadence.WEEKLY, c.get(0).cadence);
    }

    @Test
    public void yearlySubscription_detected() {
        List<Txn> h = new ArrayList<>();
        for (int i = 0; i < 3; i++) h.add(new Txn("Domain", 120000, daysAgo(730 - i * 365)));
        List<Candidate> c = SubscriptionDetector.detect(h, 3);
        assertEquals(1, c.size());
        assertEquals(Cadence.YEARLY, c.get(0).cadence);
    }

    @Test
    public void irregularPurchases_notDetected() {
        List<Txn> h = new ArrayList<>();
        h.add(new Txn("Random Store", 1599, daysAgo(100)));
        h.add(new Txn("Random Store", 8742, daysAgo(73)));
        h.add(new Txn("Random Store", 312, daysAgo(12)));
        assertTrue(SubscriptionDetector.detect(h, 3).isEmpty());
    }

    @Test
    public void belowMinOccurrences_notDetected() {
        List<Txn> h = new ArrayList<>();
        h.add(new Txn("Spotify", 11900, daysAgo(60)));
        h.add(new Txn("Spotify", 11900, daysAgo(30)));
        assertTrue(SubscriptionDetector.detect(h, 3).isEmpty());
    }

    @Test
    public void wildlyVaryingAmount_notDetected() {
        List<Txn> h = new ArrayList<>();
        h.add(new Txn("Variable Co", 10000, daysAgo(120)));
        h.add(new Txn("Variable Co", 90000, daysAgo(90)));
        h.add(new Txn("Variable Co", 25000, daysAgo(60)));
        h.add(new Txn("Variable Co", 70000, daysAgo(30)));
        assertTrue(SubscriptionDetector.detect(h, 3).isEmpty());
    }

    @Test
    public void predictsNextDateInFuture() {
        List<Txn> h = new ArrayList<>();
        for (int i = 0; i < 6; i++) h.add(new Txn("Netflix", 64900, daysAgo(150 - i * 30)));
        Candidate c = SubscriptionDetector.detect(h, 3).get(0);
        assertTrue(c.predictedNextDate > c.lastDate);
    }

    @Test
    public void merchantNameNormalized() {
        List<Txn> h = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            h.add(new Txn(i % 2 == 0 ? "NETFLIX" : "netflix ", 64900, daysAgo(120 - i * 30)));
        }
        List<Candidate> c = SubscriptionDetector.detect(h, 3);
        assertEquals(1, c.size());
        assertEquals(4, c.get(0).occurrences);
    }

    @Test
    public void emptyHistory_empty() {
        assertTrue(SubscriptionDetector.detect(new ArrayList<>(), 3).isEmpty());
    }

    @Test
    public void minorVarianceWithinTolerance_detected() {
        List<Txn> h = new ArrayList<>();
        long[] amts = {64900, 65000, 64800, 65100, 64900};
        for (int i = 0; i < 5; i++) h.add(new Txn("Cloud", amts[i], daysAgo(120 - i * 30)));
        assertEquals(1, SubscriptionDetector.detect(h, 3).size());
    }
}
