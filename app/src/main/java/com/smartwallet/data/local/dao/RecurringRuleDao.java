package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.RecurringRuleEntity;

import java.util.List;

@Dao
public interface RecurringRuleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(RecurringRuleEntity rule);

    @Update
    void update(RecurringRuleEntity rule);

    @Delete
    void delete(RecurringRuleEntity rule);

    @Query("UPDATE recurring_rules SET enabled = :enabled WHERE id = :id")
    void setEnabled(long id, boolean enabled);

    @Query("UPDATE recurring_rules SET nextDueDate = :nextDue WHERE id = :id")
    void updateNextDueDate(long id, long nextDue);

    @Query("SELECT * FROM recurring_rules WHERE id = :id LIMIT 1")
    RecurringRuleEntity getByIdSync(long id);

    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 ORDER BY nextDueDate ASC")
    LiveData<List<RecurringRuleEntity>> getAllEnabled();

    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 AND isIncome = 0 "
         + "ORDER BY nextDueDate ASC")
    LiveData<List<RecurringRuleEntity>> getActiveSubscriptions();

    /** Rules whose nextDueDate is now or in the past — used by the materializer worker. */
    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 "
         + "AND nextDueDate <= :now "
         + "AND (endDate IS NULL OR endDate >= :now)")
    List<RecurringRuleEntity> getDueRules(long now);

    /** Used for the upcoming-renewals card. */
    @Query("SELECT * FROM recurring_rules WHERE enabled = 1 "
         + "AND nextDueDate BETWEEN :from AND :to "
         + "ORDER BY nextDueDate ASC")
    LiveData<List<RecurringRuleEntity>> getUpcoming(long from, long to);
}
