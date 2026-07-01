package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.MerchantRuleEntity;

import java.util.List;

@Dao
public interface MerchantRuleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(MerchantRuleEntity rule);

    @Update
    void update(MerchantRuleEntity rule);

    @Delete
    void delete(MerchantRuleEntity rule);

    @Query("SELECT * FROM merchant_rules WHERE normalizedName = :norm LIMIT 1")
    MerchantRuleEntity findByNormalizedNameSync(String norm);

    @Query("UPDATE merchant_rules SET categoryId = :categoryId, "
         + "confirmCount = confirmCount + 1, userDefined = 1, "
         + "updatedAt = :now WHERE normalizedName = :norm")
    int updateMapping(String norm, long categoryId, long now);

    @Query("SELECT * FROM merchant_rules ORDER BY confirmCount DESC, displayName ASC")
    LiveData<List<MerchantRuleEntity>> getAll();

    /** All rules — used at startup to bootstrap the in-memory CategoryClassifier. */
    @Query("SELECT * FROM merchant_rules")
    List<MerchantRuleEntity> getAllSync();
}
