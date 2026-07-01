package com.smartwallet.ml;

import androidx.annotation.NonNull;

/**
 * Computes a 0–100 financial-health score from four weighted components:
 *   - Budget adherence      (35%)  how well spending stayed within budgets
 *   - Savings rate          (30%)  (income - spend) / income
 *   - Income/expense ratio  (20%)  spending comfortably below income
 *   - Category diversification (15%) spending spread vs concentrated
 *
 * Pure Java — JVM-tested. Each sub-score is clamped to [0,1] before weighting.
 */
public final class HealthScoreCalculator {

    private HealthScoreCalculator() {}

    public static final class Input {
        public long incomeMinor;
        public long spendMinor;
        public long totalBudgetMinor;     // sum of category budgets (0 = none set)
        public long overBudgetMinor;      // total amount over budget across categories
        public double[] categorySharePercents; // each category's share of spend (sums ~100)
    }

    public static final class Score {
        public final int total;            // 0..100
        public final int budgetAdherence;  // 0..100 sub-scores (for display)
        public final int savingsRate;
        public final int incomeExpense;
        public final int diversification;

        Score(int total, int budget, int savings, int incomeExpense, int diversification) {
            this.total = total;
            this.budgetAdherence = budget;
            this.savingsRate = savings;
            this.incomeExpense = incomeExpense;
            this.diversification = diversification;
        }
    }

    @NonNull
    public static Score compute(@NonNull Input in) {
        double budget = budgetAdherence(in);
        double savings = savingsRate(in);
        double ratio = incomeExpenseRatio(in);
        double diversity = diversification(in.categorySharePercents);

        double weighted = 0.35 * budget + 0.30 * savings + 0.20 * ratio + 0.15 * diversity;
        int total = (int) Math.round(clamp01(weighted) * 100);

        return new Score(total,
                pct(budget), pct(savings), pct(ratio), pct(diversity));
    }

    private static double budgetAdherence(Input in) {
        if (in.totalBudgetMinor <= 0) return 0.7; // neutral-ish when no budgets set
        double overFraction = (double) in.overBudgetMinor / in.totalBudgetMinor;
        return clamp01(1.0 - overFraction);
    }

    private static double savingsRate(Input in) {
        if (in.incomeMinor <= 0) return 0.0;
        double rate = (double) (in.incomeMinor - in.spendMinor) / in.incomeMinor;
        // Map a 0–30% savings rate onto 0–1; 30%+ is full marks.
        return clamp01(rate / 0.30);
    }

    private static double incomeExpenseRatio(Input in) {
        if (in.incomeMinor <= 0) return 0.0;
        double ratio = (double) in.spendMinor / in.incomeMinor;
        // Spending all income -> 0; spending half or less -> 1.
        return clamp01(1.0 - (ratio - 0.5) / 0.5);
    }

    /**
     * Diversification via a normalized Herfindahl index: spending concentrated in
     * one category scores low; spread across many scores high.
     */
    private static double diversification(double[] shares) {
        if (shares == null || shares.length == 0) return 0.5;
        int n = shares.length;
        if (n == 1) return 0.0;
        double hhi = 0;
        for (double s : shares) {
            double frac = s / 100.0;
            hhi += frac * frac;
        }
        double minHhi = 1.0 / n;       // perfectly even
        double normalized = (hhi - minHhi) / (1.0 - minHhi); // 0 even .. 1 concentrated
        return clamp01(1.0 - normalized);
    }

    private static double clamp01(double v) {
        if (v < 0) return 0;
        if (v > 1) return 1;
        return v;
    }

    private static int pct(double v) {
        return (int) Math.round(clamp01(v) * 100);
    }
}
