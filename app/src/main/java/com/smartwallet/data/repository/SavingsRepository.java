package com.smartwallet.data.repository;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.dao.SavingsDao;
import com.smartwallet.data.local.entity.SavingsContributionEntity;
import com.smartwallet.data.local.entity.SavingsGoalEntity;
import com.smartwallet.data.model.SavingsGoalWithProgress;
import com.smartwallet.util.DateUtil;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SavingsRepository {

    private final SavingsDao dao;
    private final ExpenseDao expenseDao;

    @Inject
    public SavingsRepository(SavingsDao dao, ExpenseDao expenseDao) {
        this.dao = dao;
        this.expenseDao = expenseDao;
    }

    public LiveData<List<SavingsGoalWithProgress>> getGoalsWithProgress() {
        return dao.getGoalsWithProgress();
    }

    public LiveData<List<SavingsContributionEntity>> getContributions(long goalId) {
        return dao.getContributionsForGoal(goalId);
    }

    public long createGoal(SavingsGoalEntity goal) {
        return dao.insertGoal(goal);
    }

    public void updateGoal(SavingsGoalEntity goal) {
        dao.updateGoal(goal);
    }

    public void addContribution(SavingsContributionEntity c) {
        dao.insertContribution(c);
    }

    public SavingsGoalEntity getGoalSync(long id) {
        return dao.getGoalByIdSync(id);
    }

    /**
     * Suggest a monthly auto-contribution based on the user's recent
     * income-vs-expense surplus. Returns a positive minor-unit amount (a
     * fraction of the surplus) or 0 if there's no surplus. Off the main thread.
     */
    @WorkerThread
    public long suggestMonthlyContribution() {
        long now = System.currentTimeMillis();
        long start = DateUtil.startOfMonthUtc(now);
        long end = DateUtil.endOfMonthUtc(now);
        long income = expenseDao.getTotalIncomeInRangeSync(start, end);
        long spent = expenseDao.getTotalSpendingInRangeSync(start, end);
        long surplus = income - spent;
        if (surplus <= 0) return 0;
        // Suggest setting aside ~20% of the surplus.
        return surplus / 5;
    }
}
