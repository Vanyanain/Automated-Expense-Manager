package com.smartwallet.data.repository;

import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.CategoryDao;
import com.smartwallet.data.local.entity.CategoryEntity;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class CategoryRepository {

    private final CategoryDao dao;

    @Inject
    public CategoryRepository(CategoryDao dao) {
        this.dao = dao;
    }

    public LiveData<List<CategoryEntity>> getExpenseCategories() {
        return dao.getExpenseCategories();
    }

    public LiveData<List<CategoryEntity>> getIncomeCategories() {
        return dao.getIncomeCategories();
    }

    public LiveData<List<CategoryEntity>> getAllVisible() {
        return dao.getAllVisible();
    }

    public CategoryEntity getByIdSync(long id) {
        return dao.getByIdSync(id);
    }

    public CategoryEntity findByNameSync(String name) {
        return dao.findByNameSync(name);
    }

    public long insert(CategoryEntity c) {
        return dao.insert(c);
    }
}
