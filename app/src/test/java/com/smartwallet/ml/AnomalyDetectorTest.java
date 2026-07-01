package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.AnomalyDetector.Anomaly;
import com.smartwallet.ml.AnomalyDetector.Point;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class AnomalyDetectorTest {

    private List<Point> normalCategory(long catId) {
        List<Point> pts = new ArrayList<>();
        long[] normal = {18000, 19000, 20000, 21000, 22000, 19500, 20500};
        for (int i = 0; i < normal.length; i++) pts.add(new Point("n" + i, catId, normal[i], i));
        return pts;
    }

    @Test public void detectsSingleOutlier() {
        List<Point> pts = normalCategory(1);
        pts.add(new Point("OUT", 1, 200000, 99));
        List<Anomaly> a = AnomalyDetector.detect(pts);
        assertEquals(1, a.size());
        assertEquals("OUT", a.get(0).expenseId);
        assertTrue(a.get(0).zScore > 2.5);
    }

    @Test public void smallCategoryIgnored() {
        List<Point> small = new ArrayList<>();
        small.add(new Point("s1", 2, 1000, 1));
        small.add(new Point("s2", 2, 999999, 2));
        assertTrue(AnomalyDetector.detect(small).isEmpty());
    }

    @Test public void identicalValuesNoAnomaly() {
        List<Point> same = new ArrayList<>();
        for (int i = 0; i < 8; i++) same.add(new Point("e" + i, 3, 5000, i));
        assertTrue(AnomalyDetector.detect(same).isEmpty());
    }

    @Test public void normalSpreadNoFalsePositive() {
        List<Point> spread = new ArrayList<>();
        long[] vals = {10000, 11000, 12000, 9000, 10500, 11500, 9500};
        for (int i = 0; i < vals.length; i++) spread.add(new Point("v" + i, 4, vals[i], i));
        assertTrue(AnomalyDetector.detect(spread).isEmpty());
    }

    @Test public void multiCategoryIsolatesOutlier() {
        List<Point> multi = new ArrayList<>();
        long[] vals = {10000, 11000, 12000, 9000, 10500, 11500, 9500};
        for (int i = 0; i < vals.length; i++) multi.add(new Point("v" + i, 4, vals[i], i));
        multi.addAll(normalCategory(5));
        multi.add(new Point("BIG", 5, 500000, 50));
        List<Anomaly> a = AnomalyDetector.detect(multi);
        assertEquals(1, a.size());
        assertEquals("BIG", a.get(0).expenseId);
    }

    @Test public void underspendNotFlagged() {
        List<Point> under = new ArrayList<>();
        long[] u = {20000, 21000, 19000, 20500, 19500, 20000};
        for (int i = 0; i < u.length; i++) under.add(new Point("u" + i, 6, u[i], i));
        under.add(new Point("LOW", 6, 100, 7));
        assertTrue(AnomalyDetector.detect(under).isEmpty());
    }
}
