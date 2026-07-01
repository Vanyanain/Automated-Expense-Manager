package com.smartwallet.ui.dashboard;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.model.CategoryTotal;
import com.smartwallet.data.model.DailyTotal;
import com.smartwallet.data.model.MerchantTotal;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.FeaturePrefs;
import com.smartwallet.data.repository.CategoryRepository;
import com.smartwallet.data.repository.ExpenseRepository;
import com.smartwallet.data.repository.InsightsRepository;
import com.smartwallet.ml.AnomalyDetector;
import com.smartwallet.ml.HealthScoreCalculator;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.DateUtil;

import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class DashboardViewModel extends ViewModel {

    private final ExpenseRepository repo;
    private final InsightsRepository insightsRepo;
    private final FeaturePrefs featurePrefs;
    private final AppExecutors executors;

    private final long monthStart;
    private final long monthEnd;

    private final LiveData<Long> totalSpent;
    private final LiveData<Long> totalIncome;
    private final LiveData<List<CategoryTotal>> categoryBreakdown;
    private final LiveData<List<DailyTotal>> dailyTotals;
    private final LiveData<List<MerchantTotal>> topMerchants;
    private final LiveData<List<CategoryEntity>> categories;
    private final LiveData<Integer> pendingDraftCount;

    private final MutableLiveData<HealthScoreCalculator.Score> healthScore = new MutableLiveData<>();
    private final MutableLiveData<List<AnomalyDetector.Anomaly>> anomalies = new MutableLiveData<>();
    private final MutableLiveData<Integer> streak = new MutableLiveData<>(0);

    @Inject
    public DashboardViewModel(ExpenseRepository repo, CategoryRepository categoryRepo,
                              InsightsRepository insightsRepo, FeaturePrefs featurePrefs,
                              AppExecutors executors) {
        this.repo = repo;
        this.insightsRepo = insightsRepo;
        this.featurePrefs = featurePrefs;
        this.executors = executors;
        long now = System.currentTimeMillis();
        this.monthStart = DateUtil.startOfMonthUtc(now);
        this.monthEnd = DateUtil.endOfMonthUtc(now);

        totalSpent = repo.getTotalSpending(monthStart, monthEnd);
        totalIncome = repo.getTotalIncome(monthStart, monthEnd);
        categoryBreakdown = repo.getCategoryBreakdown(monthStart, monthEnd);
        dailyTotals = repo.getDailyTotals(monthStart, monthEnd);
        topMerchants = repo.getTopMerchants(monthStart, monthEnd, 5);
        categories = categoryRepo.getAllVisible();
        pendingDraftCount = repo.getPendingCount();

        refreshInsights();
        recordStreak();
    }

    public LiveData<Long> getTotalSpent() { return totalSpent; }
    public LiveData<Long> getTotalIncome() { return totalIncome; }
    public LiveData<List<CategoryTotal>> getCategoryBreakdown() { return categoryBreakdown; }
    public LiveData<List<DailyTotal>> getDailyTotals() { return dailyTotals; }
    public LiveData<List<MerchantTotal>> getTopMerchants() { return topMerchants; }
    public LiveData<List<CategoryEntity>> getCategories() { return categories; }
    public LiveData<Integer> getPendingDraftCount() { return pendingDraftCount; }

    public LiveData<HealthScoreCalculator.Score> getHealthScore() { return healthScore; }
    public LiveData<List<AnomalyDetector.Anomaly>> getAnomalies() { return anomalies; }
    public LiveData<Integer> getStreak() { return streak; }

    public long getMonthStart() { return monthStart; }
    public long getMonthEnd() { return monthEnd; }

    public void refreshInsights() {
        executors.disk().execute(() -> {
            healthScore.postValue(insightsRepo.computeHealthScore());
            anomalies.postValue(insightsRepo.computeAnomalies());
        });
    }

    private void recordStreak() {
        executors.disk().execute(() -> {
            long epochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis());
            streak.postValue(featurePrefs.recordActivityDay(epochDay));
        });
    }
}
