package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.SavingsContributionEntity;
import com.smartwallet.data.local.entity.SavingsGoalEntity;
import com.smartwallet.data.model.SavingsGoalWithProgress;

import java.util.List;

@Dao
public interface SavingsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertGoal(SavingsGoalEntity goal);

    @Update
    void updateGoal(SavingsGoalEntity goal);

    @Delete
    void deleteGoal(SavingsGoalEntity goal);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertContribution(SavingsContributionEntity contribution);

    @Delete
    void deleteContribution(SavingsContributionEntity contribution);

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    SavingsGoalEntity getGoalByIdSync(long id);

    @Query("SELECT * FROM savings_goals WHERE archived = 0 "
         + "ORDER BY completed ASC, targetDate ASC")
    LiveData<List<SavingsGoalEntity>> getActiveGoals();

    @Query("SELECT * FROM savings_contributions WHERE goalId = :goalId "
         + "ORDER BY date DESC")
    LiveData<List<SavingsContributionEntity>> getContributionsForGoal(long goalId);

    @Query("SELECT g.id AS goalId, g.name, g.targetAmountMinor, g.currency, "
         + "g.targetDate, g.completed, "
         + "COALESCE((SELECT SUM(c.amountMinor) FROM savings_contributions c "
         + "          WHERE c.goalId = g.id), 0) AS savedMinor "
         + "FROM savings_goals g WHERE g.archived = 0 "
         + "ORDER BY g.completed ASC, g.targetDate ASC")
    LiveData<List<SavingsGoalWithProgress>> getGoalsWithProgress();
}
