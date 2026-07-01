package com.smartwallet.data.repository;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.dao.ShoppingDao;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.local.entity.ShoppingItemEntity;
import com.smartwallet.data.local.entity.ShoppingListEntity;
import com.smartwallet.data.model.ShoppingListSummary;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class ShoppingRepository {

    private final ShoppingDao dao;
    private final ExpenseDao expenseDao;

    @Inject
    public ShoppingRepository(ShoppingDao dao, ExpenseDao expenseDao) {
        this.dao = dao;
        this.expenseDao = expenseDao;
    }

    public LiveData<List<ShoppingListSummary>> getListSummaries() {
        return dao.getListSummaries();
    }

    public LiveData<List<ShoppingItemEntity>> getItems(long listId) {
        return dao.getItemsForList(listId);
    }

    public long createList(ShoppingListEntity list) {
        return dao.insertList(list);
    }

    public long addItem(ShoppingItemEntity item) {
        return dao.insertItem(item);
    }

    public void updateItem(ShoppingItemEntity item) {
        dao.updateItem(item);
    }

    public void setPurchased(long itemId, boolean purchased) {
        dao.setPurchased(itemId, purchased);
    }

    public ShoppingListEntity getListSync(long id) {
        return dao.getListByIdSync(id);
    }

    /**
     * Convert a shopping list's purchased items into a single expense, summing
     * estimated prices. Returns the new expense id, or null if nothing to add.
     * Off the main thread.
     */
    @WorkerThread
    public String convertToExpense(long listId, Long categoryId, Long accountId) {
        ShoppingListEntity list = dao.getListByIdSync(listId);
        if (list == null) return null;
        List<ShoppingItemEntity> items = dao.getItemsForListSync(listId);

        long total = 0;
        int counted = 0;
        for (ShoppingItemEntity item : items) {
            if (item.purchased && item.estimatedUnitPriceMinor != null) {
                total += item.estimatedUnitPriceMinor * Math.max(1, item.quantity);
                counted++;
            }
        }
        if (counted == 0) return null;

        ExpenseEntity e = new ExpenseEntity();
        e.merchantName = list.storeHint != null ? list.storeHint : list.name;
        e.amountMinor = total;
        e.date = System.currentTimeMillis();
        e.categoryId = categoryId;
        e.accountId = accountId;
        e.source = "SHOPPING";
        e.notes = "From shopping list: " + list.name;
        expenseDao.insert(e);

        // Mark the list completed.
        list.completed = true;
        dao.updateList(list);
        return e.id;
    }
}
