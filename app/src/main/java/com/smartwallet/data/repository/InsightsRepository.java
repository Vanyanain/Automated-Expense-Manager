package com.smartwallet.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.smartwallet.data.local.dao.BudgetDao;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.BudgetEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.model.CategoryTotal;
import com.smartwallet.ml.AnomalyDetector;
import com.smartwallet.ml.HealthScoreCalculator;
import com.smartwallet.util.DateUtil;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Builds the dashboard "insight" data: a financial-health score and spending
 * anomalies. All work is synchronous and meant to be called from a background
 * thread by the ViewModel.
 */
@Singleton
public class InsightsRepository {

    private final ExpenseDao expenseDao;
    private final BudgetDao budgetDao;

    @Inject
    public InsightsRepository(ExpenseDao expenseDao, BudgetDao budgetDao) {
        this.expenseDao = expenseDao;
        this.budgetDao = budgetDao;
    }

    /** Anomalies over the last ~90 days of (confirmed) expenses. */
    @WorkerThread
    @NonNull
    public List<AnomalyDetector.Anomaly> computeAnomalies() {
        long now = System.currentTimeMillis();
        long from = DateUtil.addDays(now, -90);
        List<ExpenseEntity> recent = expenseDao.getInRangeSync(from, now);
        List<AnomalyDetector.Point> points = new ArrayList<>();
        for (ExpenseEntity e : recent) {
            if (e.isIncome || e.isTransfer || e.pending) continue;
            long cat = e.categoryId != null ? e.categoryId : 0L;
            points.add(new AnomalyDetector.Point(e.id, cat, e.amountMinor, e.date));
        }
        return AnomalyDetector.detect(points);
    }

    /** Financial-health score for the current month. */
    @WorkerThread
    @NonNull
    public HealthScoreCalculator.Score computeHealthScore() {
        long now = System.currentTimeMillis();
        long from = DateUtil.startOfMonthUtc(now);
        long to = DateUtil.endOfMonthUtc(now);

        long income = expenseDao.getTotalIncomeInRangeSync(from, to);
        long spend = expenseDao.getTotalSpendingInRangeSync(from, to);

        long totalBudget = 0, overBudget = 0;
        List<BudgetEntity> budgets = budgetDao.getAllEnabledSync();
        for (BudgetEntity b : budgets) {
            totalBudget += b.amountMinor;
            if (b.categoryId != null) {
                long catSpend = expenseDao.getCategoryTotalInRange(b.categoryId, from, to);
                if (catSpend > b.amountMinor) overBudget += (catSpend - b.amountMinor);
            }
        }

        // Category shares of spend (percent) for diversification.
        List<CategoryTotal> breakdown = expenseDao.getCategoryTotalsInRangeSync(from, to);
        double[] shares;
        if (spend > 0 && !breakdown.isEmpty()) {
            shares = new double[breakdown.size()];
            for (int i = 0; i < breakdown.size(); i++) {
                shares[i] = 100.0 * breakdown.get(i).totalMinor / spend;
            }
        } else {
            shares = new double[]{100};
        }

        HealthScoreCalculator.Input in = new HealthScoreCalculator.Input();
        in.incomeMinor = income;
        in.spendMinor = spend;
        in.totalBudgetMinor = totalBudget;
        in.overBudgetMinor = overBudget;
        in.categorySharePercents = shares;
        return HealthScoreCalculator.compute(in);
    }
}
