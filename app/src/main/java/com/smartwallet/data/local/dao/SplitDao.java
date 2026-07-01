package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.SplitGroupEntity;
import com.smartwallet.data.local.entity.SplitShareEntity;
import com.smartwallet.data.model.MemberBalance;

import java.util.List;

@Dao
public interface SplitDao {

    // groups
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertGroup(SplitGroupEntity group);

    @Update
    void updateGroup(SplitGroupEntity group);

    @Delete
    void deleteGroup(SplitGroupEntity group);

    @Query("SELECT * FROM split_groups WHERE archived = 0 ORDER BY createdAt DESC")
    LiveData<List<SplitGroupEntity>> getActiveGroups();

    @Query("SELECT * FROM split_groups WHERE id = :id LIMIT 1")
    SplitGroupEntity getGroupByIdSync(String id);

    // shares
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertShare(SplitShareEntity share);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertAllShares(List<SplitShareEntity> shares);

    @Update
    void updateShare(SplitShareEntity share);

    @Delete
    void deleteShare(SplitShareEntity share);

    @Query("UPDATE split_shares SET settled = :settled WHERE id = :id")
    void setSettled(long id, boolean settled);

    @Query("SELECT * FROM split_shares WHERE expenseId = :expenseId")
    LiveData<List<SplitShareEntity>> getSharesForExpense(String expenseId);

    @Query("SELECT * FROM split_shares WHERE groupId = :groupId ORDER BY createdAt DESC")
    LiveData<List<SplitShareEntity>> getSharesForGroup(String groupId);

    @Query("SELECT * FROM split_shares WHERE groupId = :groupId")
    List<SplitShareEntity> getSharesForGroupSync(String groupId);

    @Query("SELECT * FROM split_shares WHERE expenseId = :expenseId")
    List<SplitShareEntity> getSharesForExpenseSync(String expenseId);

    /**
     * Net balance per member in a group:
     *   amount they owe (sum of unsettled shares) — negative if they owe,
     *   amount they're owed — positive.
     *
     * The expense's primary payer is treated as having paid the full amount;
     * other members' shares represent what they owe to the payer.
     */
    @Query("SELECT memberName, "
         + "COALESCE(SUM(CASE WHEN settled = 0 THEN amountMinor ELSE 0 END), 0) AS owedMinor "
         + "FROM split_shares WHERE groupId = :groupId "
         + "GROUP BY memberName")
    LiveData<List<MemberBalance>> getMemberBalances(String groupId);
}
