package com.smartwallet.ui.goals;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.SavingsContributionEntity;
import com.smartwallet.data.local.entity.SavingsGoalEntity;
import com.smartwallet.data.model.SavingsGoalWithProgress;
import com.smartwallet.data.repository.SavingsRepository;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class GoalsViewModel extends ViewModel {

    private final SavingsRepository repo;
    private final AppExecutors executors;
    private final MutableLiveData<Long> suggestion = new MutableLiveData<>(0L);

    @Inject
    public GoalsViewModel(SavingsRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
        loadSuggestion();
    }

    public LiveData<List<SavingsGoalWithProgress>> getGoals() {
        return repo.getGoalsWithProgress();
    }

    public LiveData<Long> getSuggestion() { return suggestion; }

    private void loadSuggestion() {
        executors.disk().execute(() -> suggestion.postValue(repo.suggestMonthlyContribution()));
    }

    public void createGoal(String name, long targetMinor, String currency) {
        executors.disk().execute(() -> {
            SavingsGoalEntity g = new SavingsGoalEntity();
            g.name = name;
            g.targetAmountMinor = targetMinor;
            g.currency = currency;
            repo.createGoal(g);
        });
    }

    public void addContribution(long goalId, long amountMinor, String currency) {
        executors.disk().execute(() -> {
            SavingsContributionEntity c = new SavingsContributionEntity();
            c.goalId = goalId;
            c.amountMinor = amountMinor;
            c.currency = currency;
            c.date = System.currentTimeMillis();
            repo.addContribution(c);
        });
    }
}
