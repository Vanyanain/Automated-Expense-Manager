package com.smartwallet.ml;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Detects likely subscriptions from transaction history: the same merchant
 * charging a similar amount at a consistent cadence (weekly / monthly / yearly).
 *
 * Pure Java — unit-tested on the JVM. The caller feeds in minimal transaction
 * records; the detector groups by normalized merchant, then looks for a stable
 * interval among the dates.
 */
public final class SubscriptionDetector {

    private SubscriptionDetector() {}

    private static final long DAY = 24L * 60 * 60 * 1000;

    /** A minimal transaction record the detector needs. */
    public static final class Txn {
        public final String merchant;
        public final long amountMinor;
        public final long date; // epoch millis

        public Txn(String merchant, long amountMinor, long date) {
            this.merchant = merchant;
            this.amountMinor = amountMinor;
            this.date = date;
        }
    }

    public enum Cadence { WEEKLY, MONTHLY, YEARLY }

    /** A detected recurring-payment candidate. */
    public static final class Candidate {
        public final String merchant;
        public final long typicalAmountMinor;
        public final Cadence cadence;
        public final int occurrences;
        public final long lastDate;
        /** Predicted next charge date (lastDate + one period). */
        public final long predictedNextDate;
        public final double confidence; // 0..1

        Candidate(String merchant, long amount, Cadence cadence, int occurrences,
                  long lastDate, long predictedNextDate, double confidence) {
            this.merchant = merchant;
            this.typicalAmountMinor = amount;
            this.cadence = cadence;
            this.occurrences = occurrences;
            this.lastDate = lastDate;
            this.predictedNextDate = predictedNextDate;
            this.confidence = confidence;
        }
    }

    // Expected interval (days) and tolerance for each cadence.
    private static final int[] WEEKLY = {7, 2};
    private static final int[] MONTHLY = {30, 5};
    private static final int[] YEARLY = {365, 20};

    /**
     * @param history all (non-income) transactions
     * @param minOccurrences how many charges before we call it a subscription
     * @return candidates sorted by descending confidence
     */
    @NonNull
    public static List<Candidate> detect(@NonNull List<Txn> history, int minOccurrences) {
        // Group by normalized merchant.
        Map<String, List<Txn>> byMerchant = new HashMap<>();
        for (Txn t : history) {
            if (t.merchant == null || t.merchant.trim().isEmpty()) continue;
            byMerchant.computeIfAbsent(normalize(t.merchant), k -> new ArrayList<>()).add(t);
        }

        List<Candidate> candidates = new ArrayList<>();
        for (Map.Entry<String, List<Txn>> e : byMerchant.entrySet()) {
            List<Txn> txns = e.getValue();
            if (txns.size() < minOccurrences) continue;

            txns.sort((a, b) -> Long.compare(a.date, b.date));

            // Amount stability: most charges within 15% of the median.
            long median = medianAmount(txns);
            int stableAmount = 0;
            for (Txn t : txns) {
                if (median == 0 || Math.abs(t.amountMinor - median) <= median * 0.15) stableAmount++;
            }
            double amountStability = (double) stableAmount / txns.size();
            if (amountStability < 0.6) continue;

            // Interval stability.
            List<Long> gapsDays = new ArrayList<>();
            for (int i = 1; i < txns.size(); i++) {
                gapsDays.add((txns.get(i).date - txns.get(i - 1).date) / DAY);
            }
            Cadence cadence = classifyCadence(gapsDays);
            if (cadence == null) continue;

            double intervalStability = intervalStability(gapsDays, cadence);
            double confidence = 0.5 * amountStability + 0.5 * intervalStability;
            if (confidence < 0.5) continue;

            long last = txns.get(txns.size() - 1).date;
            long predicted = last + (long) periodDays(cadence) * DAY;

            candidates.add(new Candidate(
                    displayName(txns), median, cadence, txns.size(),
                    last, predicted, confidence));
        }

        candidates.sort((a, b) -> Double.compare(b.confidence, a.confidence));
        return candidates;
    }

    // ----- helpers -----

    static String normalize(String merchant) {
        return merchant.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static String displayName(List<Txn> txns) {
        // Use the most recent original spelling.
        return txns.get(txns.size() - 1).merchant.trim();
    }

    private static long medianAmount(List<Txn> txns) {
        List<Long> amounts = new ArrayList<>();
        for (Txn t : txns) amounts.add(t.amountMinor);
        Collections.sort(amounts);
        int n = amounts.size();
        if (n == 0) return 0;
        return n % 2 == 1 ? amounts.get(n / 2)
                : (amounts.get(n / 2 - 1) + amounts.get(n / 2)) / 2;
    }

    private static Cadence classifyCadence(List<Long> gapsDays) {
        if (gapsDays.isEmpty()) return null;
        double avg = gapsDays.stream().mapToLong(Long::longValue).average().orElse(0);
        if (within(avg, WEEKLY)) return Cadence.WEEKLY;
        if (within(avg, MONTHLY)) return Cadence.MONTHLY;
        if (within(avg, YEARLY)) return Cadence.YEARLY;
        return null;
    }

    private static boolean within(double value, int[] spec) {
        return Math.abs(value - spec[0]) <= spec[1];
    }

    private static int periodDays(Cadence c) {
        switch (c) {
            case WEEKLY: return 7;
            case YEARLY: return 365;
            case MONTHLY:
            default: return 30;
        }
    }

    private static double intervalStability(List<Long> gapsDays, Cadence cadence) {
        int target = periodDays(cadence);
        int tolerance = cadence == Cadence.WEEKLY ? WEEKLY[1]
                : cadence == Cadence.YEARLY ? YEARLY[1] : MONTHLY[1];
        int good = 0;
        for (long g : gapsDays) {
            if (Math.abs(g - target) <= tolerance) good++;
        }
        return gapsDays.isEmpty() ? 0 : (double) good / gapsDays.size();
    }
}
