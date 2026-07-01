package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.BudgetEntity;

import java.util.List;

@Dao
public interface BudgetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(BudgetEntity budget);

    @Update
    void update(BudgetEntity budget);

    @Delete
    void delete(BudgetEntity budget);

    @Query("UPDATE budgets SET enabled = :enabled WHERE id = :id")
    void setEnabled(long id, boolean enabled);

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    BudgetEntity getByIdSync(long id);

    @Query("SELECT * FROM budgets WHERE enabled = 1 ORDER BY categoryId IS NULL DESC, id ASC")
    LiveData<List<BudgetEntity>> getAllEnabled();

    @Query("SELECT * FROM budgets WHERE enabled = 1")
    List<BudgetEntity> getAllEnabledSync();

    @Query("SELECT * FROM budgets WHERE enabled = 1 AND categoryId = :categoryId LIMIT 1")
    LiveData<BudgetEntity> getForCategory(long categoryId);

    /** Total budget (no specific category). */
    @Query("SELECT * FROM budgets WHERE enabled = 1 AND categoryId IS NULL LIMIT 1")
    LiveData<BudgetEntity> getTotalBudget();
}
