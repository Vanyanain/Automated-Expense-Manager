package com.smartwallet.data.repository;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.BudgetDao;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.BudgetEntity;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class BudgetRepository {

    private final BudgetDao budgetDao;
    private final ExpenseDao expenseDao;

    @Inject
    public BudgetRepository(BudgetDao budgetDao, ExpenseDao expenseDao) {
        this.budgetDao = budgetDao;
        this.expenseDao = expenseDao;
    }

    public LiveData<List<BudgetEntity>> getAllEnabled() {
        return budgetDao.getAllEnabled();
    }

    public long insert(BudgetEntity b) {
        return budgetDao.insert(b);
    }

    public void update(BudgetEntity b) {
        budgetDao.update(b);
    }

    public void delete(BudgetEntity b) {
        budgetDao.delete(b);
    }

    /** Spent amount for a budget's category within a period (minor units). */
    @WorkerThread
    public long getSpent(BudgetEntity budget, long from, long to) {
        if (budget.categoryId == null) {
            return expenseDao.getTotalSpendingInRangeSync(from, to);
        }
        return expenseDao.getCategoryTotalInRange(budget.categoryId, from, to);
    }
}
