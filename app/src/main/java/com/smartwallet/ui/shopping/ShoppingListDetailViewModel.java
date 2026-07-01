package com.smartwallet.ui.shopping;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.smartwallet.data.local.entity.ShoppingItemEntity;
import com.smartwallet.data.repository.ShoppingRepository;
import com.smartwallet.util.AppExecutors;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ShoppingListDetailViewModel extends ViewModel {

    private final ShoppingRepository repo;
    private final AppExecutors executors;
    private final MutableLiveData<String> converted = new MutableLiveData<>();

    @Inject
    public ShoppingListDetailViewModel(ShoppingRepository repo, AppExecutors executors) {
        this.repo = repo;
        this.executors = executors;
    }

    public LiveData<List<ShoppingItemEntity>> getItems(long listId) {
        return repo.getItems(listId);
    }

    public LiveData<String> getConverted() { return converted; }

    public void addItem(long listId, String name, Long unitPriceMinor, int quantity) {
        executors.disk().execute(() -> {
            ShoppingItemEntity item = new ShoppingItemEntity();
            item.listId = listId;
            item.name = name;
            item.estimatedUnitPriceMinor = unitPriceMinor;
            item.quantity = Math.max(1, quantity);
            repo.addItem(item);
        });
    }

    public void setPurchased(long itemId, boolean purchased) {
        executors.disk().execute(() -> repo.setPurchased(itemId, purchased));
    }

    public void convert(long listId) {
        executors.disk().execute(() -> converted.postValue(repo.convertToExpense(listId, null, null)));
    }
}
