package com.smartwallet.data.repository;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.dao.RecurringRuleDao;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.local.entity.RecurringRuleEntity;
import com.smartwallet.ml.SubscriptionDetector;
import com.smartwallet.util.DateUtil;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Recurring rules / subscriptions: CRUD, the daily materialization of due rules
 * into real expenses, and detection of likely subscriptions from history.
 */
@Singleton
public class RecurringRepository {

    private final RecurringRuleDao dao;
    private final ExpenseDao expenseDao;

    @Inject
    public RecurringRepository(RecurringRuleDao dao, ExpenseDao expenseDao) {
        this.dao = dao;
        this.expenseDao = expenseDao;
    }

    public LiveData<List<RecurringRuleEntity>> getActiveSubscriptions() {
        return dao.getActiveSubscriptions();
    }

    public LiveData<List<RecurringRuleEntity>> getUpcoming(long from, long to) {
        return dao.getUpcoming(from, to);
    }

    public long create(RecurringRuleEntity rule) {
        return dao.insert(rule);
    }

    public void update(RecurringRuleEntity rule) {
        dao.update(rule);
    }

    public void setEnabled(long id, boolean enabled) {
        dao.setEnabled(id, enabled);
    }

    public RecurringRuleEntity getByIdSync(long id) {
        return dao.getByIdSync(id);
    }

    /**
     * Materialize all rules whose nextDueDate has passed into real expenses,
     * advancing each rule's nextDueDate. Returns how many expenses were created.
     * Called daily by {@code RecurringMaterializerWorker}. Off the main thread.
     */
    @WorkerThread
    public int materializeDue() {
        long now = System.currentTimeMillis();
        List<RecurringRuleEntity> due = dao.getDueRules(now);
        int created = 0;
        for (RecurringRuleEntity rule : due) {
            // Guard against an end date.
            if (rule.endDate != null && rule.nextDueDate > rule.endDate) continue;

            if (rule.autoCreate) {
                ExpenseEntity e = new ExpenseEntity();
                e.merchantName = rule.merchantName;
                e.amountMinor = rule.amountMinor;
                e.currency = rule.currency;
                e.date = rule.nextDueDate;
                e.categoryId = rule.categoryId;
                e.accountId = rule.accountId;
                e.isIncome = rule.isIncome;
                e.source = "RECURRING";
                e.recurringRuleId = rule.id;
                e.notes = rule.notes;
                expenseDao.insert(e);
                created++;
            }
            long next = advance(rule.nextDueDate, rule.frequency, rule.intervalCount);
            dao.updateNextDueDate(rule.id, next);
        }
        return created;
    }

    private long advance(long from, String frequency, int interval) {
        if (interval < 1) interval = 1;
        switch (frequency == null ? "MONTHLY" : frequency) {
            case "DAILY":   return DateUtil.addDays(from, interval);
            case "WEEKLY":  return DateUtil.addDays(from, 7 * interval);
            case "YEARLY":  return DateUtil.addMonths(from, 12 * interval);
            case "MONTHLY":
            default:        return DateUtil.addMonths(from, interval);
        }
    }

    /**
     * Analyze expense history and return likely-subscription candidates the user
     * hasn't already turned into rules. Off the main thread.
     */
    @WorkerThread
    public List<SubscriptionDetector.Candidate> detectCandidates() {
        List<ExpenseEntity> history = expenseDao.getAllForAnalysisSync();
        List<SubscriptionDetector.Txn> txns = new ArrayList<>();
        for (ExpenseEntity e : history) {
            txns.add(new SubscriptionDetector.Txn(e.merchantName, e.amountMinor, e.date));
        }
        return SubscriptionDetector.detect(txns, 3);
    }
}
