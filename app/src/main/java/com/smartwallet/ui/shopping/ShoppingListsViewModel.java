package com.smartwallet.ui.shopping;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.ShoppingListEntity;
import com.smartwallet.data.model.ShoppingListSummary;
import com.smartwallet.data.repository.ShoppingRepository;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ShoppingListsViewModel extends ViewModel {

    private final ShoppingRepository repo;
    private final AppExecutors executors;

    @Inject
    public ShoppingListsViewModel(ShoppingRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<List<ShoppingListSummary>> getLists() {
        return repo.getListSummaries();
    }

    public void createList(String name) {
        executors.disk().execute(() -> {
            ShoppingListEntity l = new ShoppingListEntity();
            l.name = name;
            repo.createList(l);
        });
    }
}
