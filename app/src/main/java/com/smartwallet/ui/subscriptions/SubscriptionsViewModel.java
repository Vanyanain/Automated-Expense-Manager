package com.smartwallet.ui.subscriptions;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.RecurringRuleEntity;
import com.smartwallet.data.repository.RecurringRepository;
import com.smartwallet.ml.SubscriptionDetector;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.DateUtil;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class SubscriptionsViewModel extends ViewModel {

    private final RecurringRepository repo;
    private final AppExecutors executors;
    private final MutableLiveData<List<SubscriptionDetector.Candidate>> detected = new MutableLiveData<>();

    @Inject
    public SubscriptionsViewModel(RecurringRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<List<RecurringRuleEntity>> getSubscriptions() {
        return repo.getActiveSubscriptions();
    }

    public LiveData<List<SubscriptionDetector.Candidate>> getDetected() { return detected; }

    /** Sum of normalized monthly cost across all active subscriptions (minor). */
    public long monthlyTotal(List<RecurringRuleEntity> subs) {
        if (subs == null) return 0;
        long total = 0;
        for (RecurringRuleEntity r : subs) {
            switch (r.frequency == null ? "MONTHLY" : r.frequency) {
                case "DAILY":   total += r.amountMinor * 30 / Math.max(1, r.intervalCount); break;
                case "WEEKLY":  total += r.amountMinor * 52 / 12 / Math.max(1, r.intervalCount); break;
                case "YEARLY":  total += r.amountMinor / 12 / Math.max(1, r.intervalCount); break;
                case "MONTHLY":
                default:        total += r.amountMinor / Math.max(1, r.intervalCount); break;
            }
        }
        return total;
    }

    public void create(String merchant, long amountMinor, String frequency, String currency) {
        executors.disk().execute(() -> {
            RecurringRuleEntity r = new RecurringRuleEntity();
            r.merchantName = merchant;
            r.amountMinor = amountMinor;
            r.frequency = frequency;
            r.currency = currency;
            r.startDate = System.currentTimeMillis();
            r.nextDueDate = nextDue(System.currentTimeMillis(), frequency);
            repo.create(r);
        });
    }

    private long nextDue(long from, String frequency) {
        switch (frequency == null ? "MONTHLY" : frequency) {
            case "DAILY":  return DateUtil.addDays(from, 1);
            case "WEEKLY": return DateUtil.addDays(from, 7);
            case "YEARLY": return DateUtil.addMonths(from, 12);
            default:       return DateUtil.addMonths(from, 1);
        }
    }

    public void detectFromHistory() {
        executors.disk().execute(() -> detected.postValue(repo.detectCandidates()));
    }

    public void acceptCandidate(SubscriptionDetector.Candidate c, String currency) {
        executors.disk().execute(() -> {
            RecurringRuleEntity r = new RecurringRuleEntity();
            r.merchantName = c.merchant;
            r.amountMinor = c.typicalAmountMinor;
            r.frequency = c.cadence.name();
            r.currency = currency;
            r.startDate = c.lastDate;
            r.nextDueDate = c.predictedNextDate;
            r.autoCreate = false; // user can enable
            repo.create(r);
        });
    }
}
