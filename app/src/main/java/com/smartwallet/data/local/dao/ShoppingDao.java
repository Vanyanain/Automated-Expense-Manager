package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.ShoppingItemEntity;
import com.smartwallet.data.local.entity.ShoppingListEntity;
import com.smartwallet.data.model.ShoppingListSummary;

import java.util.List;

@Dao
public interface ShoppingDao {

    // lists
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertList(ShoppingListEntity list);

    @Update
    void updateList(ShoppingListEntity list);

    @Delete
    void deleteList(ShoppingListEntity list);

    @Query("SELECT * FROM shopping_lists WHERE archived = 0 ORDER BY createdAt DESC")
    LiveData<List<ShoppingListEntity>> getActiveLists();

    @Query("SELECT * FROM shopping_lists WHERE id = :id LIMIT 1")
    ShoppingListEntity getListByIdSync(long id);

    @Query("SELECT l.id AS listId, l.name AS name, l.completed AS completed, "
         + "COUNT(i.id) AS itemCount, "
         + "SUM(CASE WHEN i.purchased = 1 THEN 1 ELSE 0 END) AS purchasedCount, "
         + "COALESCE(SUM(COALESCE(i.estimatedUnitPriceMinor, 0) * i.quantity), 0) "
         + "  AS estimatedTotalMinor "
         + "FROM shopping_lists l "
         + "LEFT JOIN shopping_items i ON i.listId = l.id "
         + "WHERE l.archived = 0 "
         + "GROUP BY l.id ORDER BY l.createdAt DESC")
    LiveData<List<ShoppingListSummary>> getListSummaries();

    // items
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertItem(ShoppingItemEntity item);

    @Update
    void updateItem(ShoppingItemEntity item);

    @Delete
    void deleteItem(ShoppingItemEntity item);

    @Query("UPDATE shopping_items SET purchased = :purchased WHERE id = :id")
    void setPurchased(long id, boolean purchased);

    @Query("SELECT * FROM shopping_items WHERE listId = :listId "
         + "ORDER BY purchased ASC, sortOrder ASC, name ASC")
    LiveData<List<ShoppingItemEntity>> getItemsForList(long listId);

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY sortOrder ASC")
    List<ShoppingItemEntity> getItemsForListSync(long listId);

    @Query("DELETE FROM shopping_items WHERE listId = :listId AND purchased = 1")
    int clearPurchased(long listId);
}
