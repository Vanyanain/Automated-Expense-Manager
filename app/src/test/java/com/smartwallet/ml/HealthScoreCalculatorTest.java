package com.smartwallet.ml;

import static org.junit.Assert.assertTrue;

import com.smartwallet.ml.HealthScoreCalculator.Input;
import com.smartwallet.ml.HealthScoreCalculator.Score;

import org.junit.Test;

public class HealthScoreCalculatorTest {

    private Input mk(long inc, long spend, long budget, long over, double[] shares) {
        Input i = new Input();
        i.incomeMinor = inc;
        i.spendMinor = spend;
        i.totalBudgetMinor = budget;
        i.overBudgetMinor = over;
        i.categorySharePercents = shares;
        return i;
    }

    @Test public void healthyHighScore() {
        Score s = HealthScoreCalculator.compute(
                mk(10000000, 6000000, 6000000, 0, new double[]{25, 25, 25, 25}));
        assertTrue(s.total >= 70);
    }

    @Test public void unhealthyLowScore() {
        Score s = HealthScoreCalculator.compute(
                mk(10000000, 10000000, 5000000, 3000000, new double[]{90, 5, 5}));
        assertTrue(s.total <= 40);
    }

    @Test public void overspendDropsScore() {
        Score before = HealthScoreCalculator.compute(
                mk(10000000, 5000000, 5000000, 0, new double[]{50, 50}));
        Score after = HealthScoreCalculator.compute(
                mk(10000000, 7000000, 5000000, 2000000, new double[]{50, 50}));
        assertTrue(after.total < before.total);
    }

    @Test public void scoreBounded() {
        Score s = HealthScoreCalculator.compute(
                mk(10000000, 6000000, 6000000, 0, new double[]{25, 25, 25, 25}));
        assertTrue(s.total >= 0 && s.total <= 100);
        assertTrue(s.savingsRate >= 0 && s.savingsRate <= 100);
    }

    @Test public void noIncomeStillInRange() {
        Score s = HealthScoreCalculator.compute(
                mk(0, 5000000, 0, 0, new double[]{50, 50}));
        assertTrue(s.total >= 0 && s.total <= 100);
    }

    @Test public void evenSpreadMoreDiverseThanConcentrated() {
        Score concentrated = HealthScoreCalculator.compute(
                mk(10000000, 5000000, 5000000, 0, new double[]{100}));
        Score even = HealthScoreCalculator.compute(
                mk(10000000, 5000000, 5000000, 0, new double[]{20, 20, 20, 20, 20}));
        assertTrue(even.diversification > concentrated.diversification);
    }
}
