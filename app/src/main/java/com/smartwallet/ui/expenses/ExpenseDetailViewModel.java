package com.smartwallet.ui.expenses;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.repository.AccountRepository;
import com.smartwallet.data.repository.CategoryRepository;
import com.smartwallet.data.repository.ExpenseRepository;
import com.smartwallet.ml.CategoryClassifier;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ExpenseDetailViewModel extends ViewModel {

    private final ExpenseRepository expenseRepo;
    private final CategoryRepository categoryRepo;
    private final AccountRepository accountRepo;
    private final CategoryClassifier classifier;
    private final AppExecutors executors;

    @Inject
    public ExpenseDetailViewModel(ExpenseRepository expenseRepo,
                                  CategoryRepository categoryRepo,
                                  AccountRepository accountRepo,
                                  CategoryClassifier classifier,
                                  AppExecutors executors) {
        this.expenseRepo = expenseRepo;
        this.categoryRepo = categoryRepo;
        this.accountRepo = accountRepo;
        this.classifier = classifier;
        this.executors = executors;
    }

    public LiveData<List<CategoryEntity>> getCategories() {
        return categoryRepo.getAllVisible();
    }

    public LiveData<List<AccountEntity>> getAccounts() {
        return accountRepo.getAllActive();
    }

    public LiveData<ExpenseEntity> getExpense(String id) {
        return expenseRepo.getById(id);
    }

    /** Suggest a category for a merchant name using the ML classifier. */
    public String suggestCategory(String merchant) {
        return classifier.classify(merchant).category;
    }

    public interface SaveCallback { void onSaved(); }

    public void save(ExpenseEntity expense, String merchantForLearning,
                     long categoryId, String categoryName, SaveCallback cb) {
        executors.disk().execute(() -> {
            expenseRepo.insert(expense);
            // Learn the merchant→category mapping for future scans.
            if (merchantForLearning != null && !merchantForLearning.isEmpty()) {
                expenseRepo.recordCategorization(merchantForLearning, categoryId, categoryName);
            }
            executors.main().execute(cb::onSaved);
        });
    }

    public void delete(String id, SaveCallback cb) {
        executors.disk().execute(() -> {
            expenseRepo.softDelete(id);
            executors.main().execute(cb::onSaved);
        });
    }
}
