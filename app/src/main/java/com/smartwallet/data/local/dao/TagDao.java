package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.ExpenseTagCrossRef;
import com.smartwallet.data.local.entity.TagEntity;

import java.util.List;

@Dao
public interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TagEntity tag);

    @Update
    void update(TagEntity tag);

    @Delete
    void delete(TagEntity tag);

    @Query("SELECT * FROM tags ORDER BY usageCount DESC, name ASC")
    LiveData<List<TagEntity>> getAll();

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    TagEntity findByNameSync(String name);

    @Query("UPDATE tags SET usageCount = usageCount + 1 WHERE id = :id")
    void incrementUsage(long id);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void addTagToExpense(ExpenseTagCrossRef xref);

    @Query("DELETE FROM expense_tag_xref WHERE expenseId = :expenseId AND tagId = :tagId")
    void removeTagFromExpense(String expenseId, long tagId);

    @Query("DELETE FROM expense_tag_xref WHERE expenseId = :expenseId")
    void removeAllTagsFromExpense(String expenseId);

    @Query("SELECT t.* FROM tags t "
         + "INNER JOIN expense_tag_xref x ON x.tagId = t.id "
         + "WHERE x.expenseId = :expenseId")
    LiveData<List<TagEntity>> getTagsForExpense(String expenseId);

    @Query("SELECT x.expenseId FROM expense_tag_xref x WHERE x.tagId = :tagId")
    LiveData<List<String>> getExpenseIdsForTag(long tagId);
}
