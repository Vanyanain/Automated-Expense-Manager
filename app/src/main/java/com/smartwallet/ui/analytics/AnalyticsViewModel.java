package com.smartwallet.ui.analytics;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.repository.CategoryRepository;
import com.smartwallet.data.repository.ExpenseRepository;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.DateUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AnalyticsViewModel extends ViewModel {

    /** One month's total spend, for the comparison bar chart. */
    public static class MonthTotal {
        public final String label;     // e.g. "Mar"
        public final long totalMinor;
        public MonthTotal(String label, long totalMinor) {
            this.label = label; this.totalMinor = totalMinor;
        }
    }

    private final ExpenseRepository repo;
    private final AppExecutors executors;

    private final MutableLiveData<List<MonthTotal>> monthTotals = new MutableLiveData<>();
    private final LiveData<List<com.smartwallet.data.model.CategoryTotal>> currentCategoryBreakdown;
    private final LiveData<List<CategoryEntity>> categories;

    private static final int MONTHS_BACK = 6;

    @Inject
    public AnalyticsViewModel(ExpenseRepository repo,
                              CategoryRepository categoryRepo,
                              AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
        this.categories = categoryRepo.getAllVisible();

        long now = System.currentTimeMillis();
        this.currentCategoryBreakdown = repo.getCategoryBreakdown(
                DateUtil.startOfMonthUtc(now), DateUtil.endOfMonthUtc(now));

        loadMonthTotals(now);
    }

    public LiveData<List<MonthTotal>> getMonthTotals() { return monthTotals; }
    public LiveData<List<com.smartwallet.data.model.CategoryTotal>> getCurrentCategoryBreakdown() {
        return currentCategoryBreakdown;
    }
    public LiveData<List<CategoryEntity>> getCategories() { return categories; }

    private void loadMonthTotals(long now) {
        executors.disk().execute(() -> {
            List<MonthTotal> out = new ArrayList<>();
            SimpleDateFormat monthFmt = new SimpleDateFormat("MMM", Locale.getDefault());
            for (int i = MONTHS_BACK - 1; i >= 0; i--) {
                long anchor = DateUtil.addMonths(now, -i);
                long start = DateUtil.startOfMonthUtc(anchor);
                long end = DateUtil.endOfMonthUtc(anchor);
                long total = repo.getTotalSpendingInRangeSync(start, end);
                out.add(new MonthTotal(monthFmt.format(new Date(start)), total));
            }
            monthTotals.postValue(out);
        });
    }
}
