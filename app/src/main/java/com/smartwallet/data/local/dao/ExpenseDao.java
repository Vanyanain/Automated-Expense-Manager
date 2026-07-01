package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.model.CategoryTotal;
import com.smartwallet.data.model.DailyTotal;
import com.smartwallet.data.model.MerchantTotal;

import java.util.List;

@Dao
public interface ExpenseDao {

    // ---- writes ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(ExpenseEntity expense);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    List<Long> insertAll(List<ExpenseEntity> expenses);

    @Update
    void update(ExpenseEntity expense);

    @Delete
    void delete(ExpenseEntity expense);

    @Query("UPDATE expenses SET deleted = 1, updatedAt = :now WHERE id = :id")
    void softDelete(String id, long now);

    @Query("DELETE FROM expenses WHERE deleted = 1 AND updatedAt < :olderThan")
    int purgeDeletedOlderThan(long olderThan);

    // ---- single record reads ----
    @Query("SELECT * FROM expenses WHERE id = :id AND deleted = 0 LIMIT 1")
    LiveData<ExpenseEntity> getById(String id);

    @Query("SELECT * FROM expenses WHERE id = :id AND deleted = 0 LIMIT 1")
    ExpenseEntity getByIdSync(String id);

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    ExpenseEntity getByIdIncludingDeletedSync(String id);

    // ---- list reads ----
    @Query("SELECT * FROM expenses WHERE deleted = 0 ORDER BY date DESC, createdAt DESC")
    LiveData<List<ExpenseEntity>> getAll();

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 ORDER BY date ASC")
    java.util.List<ExpenseEntity> getAllForAnalysisSync();

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND date BETWEEN :from AND :to ORDER BY date ASC")
    java.util.List<ExpenseEntity> getInRangeSync(long from, long to);

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND taxDeductible = 1 "
         + "AND date BETWEEN :from AND :to ORDER BY date ASC")
    java.util.List<ExpenseEntity> getTaxDeductibleInRangeSync(long from, long to);

    @Query("UPDATE expenses SET taxDeductible = :deductible WHERE id = :id")
    void setTaxDeductible(String id, boolean deductible);

    @Query("SELECT * FROM expenses WHERE pending = 1 AND deleted = 0 ORDER BY date DESC")
    androidx.lifecycle.LiveData<java.util.List<ExpenseEntity>> getPendingDrafts();

    @Query("SELECT COUNT(*) FROM expenses WHERE pending = 1 AND deleted = 0")
    androidx.lifecycle.LiveData<Integer> getPendingCount();

    @Query("UPDATE expenses SET pending = 0 WHERE id = :id")
    void confirmDraft(String id);

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND pending = 0 ORDER BY date DESC LIMIT 1")
    ExpenseEntity getLatestSync();

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND date BETWEEN :from AND :to "
         + "ORDER BY date DESC")
    LiveData<List<ExpenseEntity>> getInRange(long from, long to);

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND categoryId = :categoryId "
         + "ORDER BY date DESC")
    LiveData<List<ExpenseEntity>> getByCategory(long categoryId);

    @Query("SELECT * FROM expenses WHERE deleted = 0 AND accountId = :accountId "
         + "ORDER BY date DESC")
    LiveData<List<ExpenseEntity>> getByAccount(long accountId);

    // ---- search ----
    @Query("SELECT * FROM expenses WHERE deleted = 0 AND ("
         + "merchantName LIKE '%' || :query || '%' "
         + "OR notes LIKE '%' || :query || '%') "
         + "ORDER BY date DESC LIMIT 200")
    LiveData<List<ExpenseEntity>> search(String query);

    // ---- aggregations ----
    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses "
         + "WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to")
    LiveData<Long> getTotalSpendingInRange(long from, long to);

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses "
         + "WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 1 "
         + "AND date BETWEEN :from AND :to")
    LiveData<Long> getTotalIncomeInRange(long from, long to);

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses "
         + "WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND categoryId = :categoryId "
         + "AND date BETWEEN :from AND :to")
    long getCategoryTotalInRange(long categoryId, long from, long to);

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses "
         + "WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to")
    long getTotalSpendingInRangeSync(long from, long to);

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses "
         + "WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 1 "
         + "AND date BETWEEN :from AND :to")
    long getTotalIncomeInRangeSync(long from, long to);

    @Query("SELECT categoryId, COALESCE(SUM(amountMinor), 0) AS totalMinor, "
         + "COUNT(*) AS count "
         + "FROM expenses WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to "
         + "GROUP BY categoryId ORDER BY totalMinor DESC")
    LiveData<List<CategoryTotal>> getCategoryBreakdown(long from, long to);

    @Query("SELECT categoryId, COALESCE(SUM(amountMinor), 0) AS totalMinor, "
         + "COUNT(*) AS count "
         + "FROM expenses WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to "
         + "GROUP BY categoryId ORDER BY totalMinor DESC")
    List<CategoryTotal> getCategoryTotalsInRangeSync(long from, long to);

    @Query("SELECT merchantName, COALESCE(SUM(amountMinor), 0) AS totalMinor, "
         + "COUNT(*) AS count "
         + "FROM expenses WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to "
         + "GROUP BY merchantName ORDER BY totalMinor DESC LIMIT :limit")
    LiveData<List<MerchantTotal>> getTopMerchants(long from, long to, int limit);

    @Query("SELECT (date / 86400000) * 86400000 AS dayMillis, "
         + "COALESCE(SUM(amountMinor), 0) AS totalMinor, "
         + "COUNT(*) AS count "
         + "FROM expenses WHERE deleted = 0 AND isTransfer = 0 AND isIncome = 0 "
         + "AND date BETWEEN :from AND :to "
         + "GROUP BY dayMillis ORDER BY dayMillis ASC")
    LiveData<List<DailyTotal>> getDailyTotals(long from, long to);

    // ---- duplicate detection ----
    @Query("SELECT * FROM expenses WHERE deleted = 0 "
         + "AND amountMinor = :amount AND merchantName = :merchant "
         + "AND ABS(date - :date) < :windowMillis")
    List<ExpenseEntity> findPotentialDuplicates(
        String merchant, long amount, long date, long windowMillis);
}
