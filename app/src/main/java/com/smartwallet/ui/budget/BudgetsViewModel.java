package com.smartwallet.ui.budget;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.BudgetEntity;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.repository.BudgetRepository;
import com.smartwallet.data.repository.CategoryRepository;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.DateUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class BudgetsViewModel extends ViewModel {

    /** A budget paired with its computed spend and category name. */
    public static class BudgetProgress {
        public BudgetEntity budget;
        public String categoryName;
        public long spentMinor;
    }

    private final BudgetRepository budgetRepo;
    private final AppExecutors executors;

    private final MediatorLiveData<List<BudgetProgress>> progress = new MediatorLiveData<>();
    private final Map<Long, String> categoryNames = new HashMap<>();

    private final long monthStart;
    private final long monthEnd;

    @Inject
    public BudgetsViewModel(BudgetRepository budgetRepo,
                            CategoryRepository categoryRepo,
                            AppExecutors executors) {
        this.budgetRepo = budgetRepo;
        this.executors = executors;
        long now = System.currentTimeMillis();
        this.monthStart = DateUtil.startOfMonthUtc(now);
        this.monthEnd = DateUtil.endOfMonthUtc(now);

        LiveData<List<CategoryEntity>> cats = categoryRepo.getAllVisible();
        LiveData<List<BudgetEntity>> budgets = budgetRepo.getAllEnabled();

        progress.addSource(cats, c -> {
            categoryNames.clear();
            if (c != null) for (CategoryEntity ce : c) categoryNames.put(ce.id, ce.name);
            recompute(budgets.getValue());
        });
        progress.addSource(budgets, this::recompute);
    }

    public LiveData<List<BudgetProgress>> getProgress() { return progress; }

    private void recompute(List<BudgetEntity> budgets) {
        if (budgets == null) { progress.setValue(new ArrayList<>()); return; }
        executors.disk().execute(() -> {
            List<BudgetProgress> out = new ArrayList<>();
            for (BudgetEntity b : budgets) {
                BudgetProgress bp = new BudgetProgress();
                bp.budget = b;
                bp.categoryName = b.categoryId == null ? "Total"
                        : categoryNames.getOrDefault(b.categoryId, "—");
                bp.spentMinor = budgetRepo.getSpent(b, monthStart, monthEnd);
                out.add(bp);
            }
            executors.main().execute(() -> progress.setValue(out));
        });
    }
}
