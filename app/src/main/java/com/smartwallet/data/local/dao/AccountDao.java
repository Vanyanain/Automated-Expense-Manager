package com.smartwallet.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.model.AccountBalance;

import java.util.List;

@Dao
public interface AccountDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(AccountEntity account);

    @Update
    void update(AccountEntity account);

    @Delete
    void delete(AccountEntity account);

    @Query("UPDATE accounts SET archived = :archived WHERE id = :id")
    void setArchived(long id, boolean archived);

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    AccountEntity getByIdSync(long id);

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY sortOrder ASC, name ASC")
    LiveData<List<AccountEntity>> getAllActive();

    @Query("SELECT * FROM accounts ORDER BY archived ASC, sortOrder ASC, name ASC")
    LiveData<List<AccountEntity>> getAll();

    /**
     * Current balance = opening balance
     *                 + sum(income)
     *                 - sum(expense)
     *                 + sum(transfers IN  - assumes transfers logged twice)
     *                 - sum(transfers OUT - assumes transfers logged twice)
     *
     * For simplicity here, transfers are modeled as paired records (one negative
     * on the source account, one positive on the destination) so a single SUM
     * works as long as the sign convention is enforced in the repository.
     */
    @Query("SELECT a.id AS accountId, a.name AS name, a.currency AS currency, "
         + "a.openingBalanceMinor "
         + "+ COALESCE(("
         + "    SELECT SUM(CASE WHEN e.isIncome = 1 THEN e.amountMinor "
         + "                    ELSE -e.amountMinor END) "
         + "    FROM expenses e "
         + "    WHERE e.accountId = a.id AND e.deleted = 0"
         + "  ), 0) AS balanceMinor "
         + "FROM accounts a WHERE a.archived = 0 ORDER BY a.sortOrder, a.name")
    LiveData<List<AccountBalance>> getAllBalances();

    @Query("SELECT COUNT(*) FROM accounts")
    int count();
}
