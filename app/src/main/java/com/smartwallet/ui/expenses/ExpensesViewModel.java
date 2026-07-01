package com.smartwallet.ui.expenses;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.repository.CategoryRepository;
import com.smartwallet.data.repository.ExpenseRepository;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.DateUtil;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ExpensesViewModel extends ViewModel {

    public enum Filter { ALL, WEEK, MONTH }

    private final ExpenseRepository repo;
    private final AppExecutors executors;

    private final MutableLiveData<Filter> filter = new MutableLiveData<>(Filter.ALL);
    private final MutableLiveData<String> query = new MutableLiveData<>("");

    private final LiveData<List<ExpenseEntity>> expenses;
    private final LiveData<List<CategoryEntity>> categories;

    @Inject
    public ExpensesViewModel(ExpenseRepository repo,
                             CategoryRepository categoryRepo,
                             AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
        this.categories = categoryRepo.getAllVisible();

        // Switch the underlying source whenever filter or query changes.
        expenses = Transformations.switchMap(filter, f -> {
            String q = query.getValue();
            if (q != null && !q.trim().isEmpty()) {
                return repo.search(q);
            }
            long now = System.currentTimeMillis();
            switch (f) {
                case WEEK:
                    return repo.getInRange(
                            DateUtil.startOfWeekUtc(now, java.util.Calendar.MONDAY), now);
                case MONTH:
                    return repo.getInRange(
                            DateUtil.startOfMonthUtc(now), DateUtil.endOfMonthUtc(now));
                case ALL:
                default:
                    return repo.getAll();
            }
        });
    }

    public LiveData<List<ExpenseEntity>> getExpenses() { return expenses; }
    public LiveData<List<CategoryEntity>> getCategories() { return categories; }

    public void setFilter(Filter f) { filter.setValue(f); }

    public void setQuery(String q) {
        query.setValue(q);
        // Re-trigger the switchMap by re-setting the filter value.
        filter.setValue(filter.getValue());
    }

    public void softDelete(String id) {
        executors.disk().execute(() -> repo.softDelete(id));
    }

    public void restore(String id) {
        executors.disk().execute(() -> repo.restore(id));
    }
}
