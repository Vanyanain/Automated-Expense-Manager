package com.smartwallet.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.dao.MerchantRuleDao;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.local.entity.MerchantRuleEntity;
import com.smartwallet.data.model.CategoryTotal;
import com.smartwallet.data.model.DailyTotal;
import com.smartwallet.data.model.MerchantTotal;
import com.smartwallet.ml.CategoryClassifier;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Single source of truth for expenses. ViewModels go through this; this class
 * coordinates the DAO, the in-memory {@link CategoryClassifier}, and the
 * {@code merchant_rules} table.
 */
@Singleton
public class ExpenseRepository {

    private final ExpenseDao expenseDao;
    private final MerchantRuleDao merchantRuleDao;
    private final CategoryClassifier classifier;

    @Inject
    public ExpenseRepository(ExpenseDao expenseDao,
                             MerchantRuleDao merchantRuleDao,
                             CategoryClassifier classifier) {
        this.expenseDao = expenseDao;
        this.merchantRuleDao = merchantRuleDao;
        this.classifier = classifier;
    }

    // ---- writes ----

    @WorkerThread
    public long insert(@NonNull ExpenseEntity expense) {
        expense.updatedAt = System.currentTimeMillis();
        return expenseDao.insert(expense);
    }

    @WorkerThread
    public void update(@NonNull ExpenseEntity expense) {
        expense.updatedAt = System.currentTimeMillis();
        expenseDao.update(expense);
    }

    @WorkerThread
    public void softDelete(@NonNull String id) {
        expenseDao.softDelete(id, System.currentTimeMillis());
    }

    /** Undo a soft-delete by clearing the deleted flag. */
    @WorkerThread
    public void restore(@NonNull String id) {
        ExpenseEntity e = expenseDao.getByIdIncludingDeletedSync(id);
        if (e != null) {
            e.deleted = false;
            e.updatedAt = System.currentTimeMillis();
            expenseDao.update(e);
        }
    }

    /**
     * Records that the user re-categorized this merchant. Updates both the
     * in-memory classifier and the persistent rules table so the choice
     * survives restart and is picked up on next OCR scan.
     */
    @WorkerThread
    public void recordCategorization(@NonNull String merchantName, long categoryId,
                                     @NonNull String categoryName) {
        String norm = CategoryClassifier.normalize(merchantName);
        classifier.learn(merchantName, categoryName);

        long now = System.currentTimeMillis();
        int updated = merchantRuleDao.updateMapping(norm, categoryId, now);
        if (updated == 0) {
            MerchantRuleEntity rule = new MerchantRuleEntity();
            rule.normalizedName = norm;
            rule.displayName = merchantName;
            rule.categoryId = categoryId;
            rule.confirmCount = 1;
            rule.userDefined = true;
            rule.updatedAt = now;
            merchantRuleDao.insert(rule);
        }
    }

    // ---- reads ----

    public LiveData<List<ExpenseEntity>> getAll() { return expenseDao.getAll(); }

    public LiveData<List<ExpenseEntity>> getPendingDrafts() { return expenseDao.getPendingDrafts(); }

    public LiveData<Integer> getPendingCount() { return expenseDao.getPendingCount(); }

    public void confirmDraft(@NonNull String id) { expenseDao.confirmDraft(id); }

    public LiveData<List<ExpenseEntity>> getInRange(long from, long to) {
        return expenseDao.getInRange(from, to);
    }

    public LiveData<ExpenseEntity> getById(String id) { return expenseDao.getById(id); }

    public LiveData<List<ExpenseEntity>> search(String q) {
        return expenseDao.search(q == null ? "" : q.trim());
    }

    public LiveData<Long> getTotalSpending(long from, long to) {
        return expenseDao.getTotalSpendingInRange(from, to);
    }

    public LiveData<Long> getTotalIncome(long from, long to) {
        return expenseDao.getTotalIncomeInRange(from, to);
    }

    public LiveData<List<CategoryTotal>> getCategoryBreakdown(long from, long to) {
        return expenseDao.getCategoryBreakdown(from, to);
    }

    public LiveData<List<MerchantTotal>> getTopMerchants(long from, long to, int limit) {
        return expenseDao.getTopMerchants(from, to, limit);
    }

    public LiveData<List<DailyTotal>> getDailyTotals(long from, long to) {
        return expenseDao.getDailyTotals(from, to);
    }

    /** Synchronous total spend in a range (minor units). Call off the main thread. */
    @WorkerThread
    public long getTotalSpendingInRangeSync(long from, long to) {
        return expenseDao.getTotalSpendingInRangeSync(from, to);
    }

    @WorkerThread
    public List<ExpenseEntity> findPotentialDuplicates(@NonNull String merchant,
                                                       long amount, long date,
                                                       long windowMillis) {
        return expenseDao.findPotentialDuplicates(merchant, amount, date, windowMillis);
    }
}
