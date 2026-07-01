package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.CategoryEntity;

import java.util.List;

@Dao
public interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(CategoryEntity category);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertAll(List<CategoryEntity> categories);

    @Update
    void update(CategoryEntity category);

    @Delete
    void delete(CategoryEntity category);

    @Query("UPDATE categories SET isHidden = :hidden WHERE id = :id")
    void setHidden(long id, boolean hidden);

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    CategoryEntity getByIdSync(long id);

    @Query("SELECT * FROM categories WHERE isHidden = 0 "
         + "ORDER BY isIncomeCategory ASC, sortOrder ASC, name ASC")
    LiveData<List<CategoryEntity>> getAllVisible();

    @Query("SELECT * FROM categories")
    List<CategoryEntity> getAllSync();

    @Query("SELECT * FROM categories WHERE isHidden = 0 AND isIncomeCategory = 0 "
         + "ORDER BY sortOrder ASC, name ASC")
    LiveData<List<CategoryEntity>> getExpenseCategories();

    @Query("SELECT * FROM categories WHERE isHidden = 0 AND isIncomeCategory = 1 "
         + "ORDER BY sortOrder ASC, name ASC")
    LiveData<List<CategoryEntity>> getIncomeCategories();

    @Query("SELECT * FROM categories WHERE parentId = :parentId AND isHidden = 0 "
         + "ORDER BY sortOrder ASC, name ASC")
    LiveData<List<CategoryEntity>> getSubcategories(long parentId);

    @Query("SELECT * FROM categories WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    CategoryEntity findByNameSync(String name);

    @Query("SELECT COUNT(*) FROM categories")
    int count();
}
