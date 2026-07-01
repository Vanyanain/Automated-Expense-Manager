package com.smartwallet.ml;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flags spending anomalies: expenses that are statistical outliers relative to a
 * category's own history, using a z-score (modified to need a minimum sample
 * size and a minimum absolute deviation so tiny categories don't over-trigger).
 *
 * Pure Java — JVM-tested.
 */
public final class AnomalyDetector {

    private AnomalyDetector() {}

    /** One expense, minimally. */
    public static final class Point {
        public final String id;
        public final long categoryId;
        public final long amountMinor;
        public final long date;

        public Point(String id, long categoryId, long amountMinor, long date) {
            this.id = id;
            this.categoryId = categoryId;
            this.amountMinor = amountMinor;
            this.date = date;
        }
    }

    public static final class Anomaly {
        public final String expenseId;
        public final long categoryId;
        public final long amountMinor;
        public final long categoryMeanMinor;
        public final double zScore;

        Anomaly(String expenseId, long categoryId, long amountMinor,
                long categoryMeanMinor, double zScore) {
            this.expenseId = expenseId;
            this.categoryId = categoryId;
            this.amountMinor = amountMinor;
            this.categoryMeanMinor = categoryMeanMinor;
            this.zScore = zScore;
        }
    }

    private static final int MIN_SAMPLES = 5;
    private static final double DEFAULT_THRESHOLD = 2.5;

    @NonNull
    public static List<Anomaly> detect(@NonNull List<Point> points) {
        return detect(points, DEFAULT_THRESHOLD);
    }

    /**
     * @param points all expenses to consider
     * @param zThreshold z-score above which a point is an anomaly (typically 2.5–3)
     * @return anomalies sorted by descending z-score
     */
    @NonNull
    public static List<Anomaly> detect(@NonNull List<Point> points, double zThreshold) {
        // Bucket by category.
        Map<Long, List<Point>> byCat = new HashMap<>();
        for (Point p : points) {
            byCat.computeIfAbsent(p.categoryId, k -> new ArrayList<>()).add(p);
        }

        List<Anomaly> anomalies = new ArrayList<>();
        for (Map.Entry<Long, List<Point>> e : byCat.entrySet()) {
            List<Point> cat = e.getValue();
            if (cat.size() < MIN_SAMPLES) continue;

            double mean = 0;
            for (Point p : cat) mean += p.amountMinor;
            mean /= cat.size();

            double variance = 0;
            for (Point p : cat) {
                double d = p.amountMinor - mean;
                variance += d * d;
            }
            variance /= cat.size();
            double std = Math.sqrt(variance);
            if (std <= 0) continue; // all identical -> no outliers

            for (Point p : cat) {
                double z = (p.amountMinor - mean) / std;
                // Only flag overspends (positive z), and require it to be
                // meaningfully above the mean (guard against noise on small means).
                if (z >= zThreshold && p.amountMinor > mean * 1.2) {
                    anomalies.add(new Anomaly(p.id, e.getKey(), p.amountMinor,
                            Math.round(mean), z));
                }
            }
        }

        anomalies.sort((a, b) -> Double.compare(b.zScore, a.zScore));
        return anomalies;
    }
}
