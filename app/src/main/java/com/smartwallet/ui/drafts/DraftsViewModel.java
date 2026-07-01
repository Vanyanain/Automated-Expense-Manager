package com.smartwallet.ui.drafts;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.repository.ExpenseRepository;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class DraftsViewModel extends ViewModel {

    private final ExpenseRepository repo;
    private final AppExecutors executors;

    @Inject
    public DraftsViewModel(ExpenseRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<List<ExpenseEntity>> getDrafts() {
        return repo.getPendingDrafts();
    }

    public void confirm(String id) {
        executors.disk().execute(() -> repo.confirmDraft(id));
    }

    public void discard(String id) {
        executors.disk().execute(() -> repo.softDelete(id));
    }
}
