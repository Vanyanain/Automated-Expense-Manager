package com.smartwallet.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.smartwallet.data.local.converter.Converters;
import com.smartwallet.data.local.dao.AccountDao;
import com.smartwallet.data.local.dao.BudgetDao;
import com.smartwallet.data.local.dao.CategoryDao;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.dao.MerchantRuleDao;
import com.smartwallet.data.local.dao.RecurringRuleDao;
import com.smartwallet.data.local.dao.SavingsDao;
import com.smartwallet.data.local.dao.ShoppingDao;
import com.smartwallet.data.local.dao.SplitDao;
import com.smartwallet.data.local.dao.TagDao;
import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.local.entity.BudgetEntity;
import com.smartwallet.data.local.entity.CategoryEntity;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.data.local.entity.ExpenseTagCrossRef;
import com.smartwallet.data.local.entity.MerchantRuleEntity;
import com.smartwallet.data.local.entity.RecurringRuleEntity;
import com.smartwallet.data.local.entity.SavingsContributionEntity;
import com.smartwallet.data.local.entity.SavingsGoalEntity;
import com.smartwallet.data.local.entity.ShoppingItemEntity;
import com.smartwallet.data.local.entity.ShoppingListEntity;
import com.smartwallet.data.local.entity.SplitGroupEntity;
import com.smartwallet.data.local.entity.SplitShareEntity;
import com.smartwallet.data.local.entity.TagEntity;

import net.zetetic.database.sqlcipher.SQLiteDatabase;
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
    entities = {
        ExpenseEntity.class,
        CategoryEntity.class,
        AccountEntity.class,
        BudgetEntity.class,
        SavingsGoalEntity.class,
        SavingsContributionEntity.class,
        RecurringRuleEntity.class,
        SplitGroupEntity.class,
        SplitShareEntity.class,
        TagEntity.class,
        ExpenseTagCrossRef.class,
        MerchantRuleEntity.class,
        ShoppingListEntity.class,
        ShoppingItemEntity.class
    },
    version = 1,
    exportSchema = true
)
@TypeConverters({ Converters.class })
public abstract class ExpenseDatabase extends RoomDatabase {

    public static final String DB_NAME = "smartwallet.db";

    public abstract ExpenseDao expenseDao();
    public abstract CategoryDao categoryDao();
    public abstract AccountDao accountDao();
    public abstract BudgetDao budgetDao();
    public abstract SavingsDao savingsDao();
    public abstract RecurringRuleDao recurringRuleDao();
    public abstract SplitDao splitDao();
    public abstract TagDao tagDao();
    public abstract MerchantRuleDao merchantRuleDao();
    public abstract ShoppingDao shoppingDao();

    /** Singleton instance — preferred entry point is {@link #getInstance(Context, char[])}. */
    private static volatile ExpenseDatabase INSTANCE;

    /**
     * Build (or return existing) database instance with SQLCipher encryption.
     *
     * @param ctx        app context
     * @param passphrase passphrase bytes. Owner should clear this array after the call.
     */
    public static ExpenseDatabase getInstance(@NonNull Context ctx, @NonNull char[] passphrase) {
        if (INSTANCE == null) {
            synchronized (ExpenseDatabase.class) {
                if (INSTANCE == null) {
                    // sqlcipher-android does not auto-load its native lib; load it before opening.
                    System.loadLibrary("sqlcipher");
                    // SQLCipher wants a byte[] passphrase; convert without keeping a String copy.
                    byte[] bytes = new String(passphrase).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    SupportOpenHelperFactory factory = new SupportOpenHelperFactory(bytes);
                    INSTANCE = Room.databaseBuilder(
                                ctx.getApplicationContext(),
                                ExpenseDatabase.class,
                                DB_NAME)
                            .openHelperFactory(factory)
                            .addCallback(SEED_CALLBACK)
                            .fallbackToDestructiveMigration()  // dev-only; replace with real migrations
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * For tests / preview builds — unencrypted in-memory variant.
     */
    public static ExpenseDatabase getInMemoryInstance(@NonNull Context ctx) {
        return Room.inMemoryDatabaseBuilder(ctx.getApplicationContext(), ExpenseDatabase.class)
                   .addCallback(SEED_CALLBACK)
                   .allowMainThreadQueries()
                   .build();
    }

    public static void clearInstance() {
        synchronized (ExpenseDatabase.class) {
            if (INSTANCE != null && INSTANCE.isOpen()) INSTANCE.close();
            INSTANCE = null;
        }
    }

    // -----------------------------------------------------------------
    // Seed data — runs once when DB is first created.
    // -----------------------------------------------------------------

    private static final ExecutorService SEED_EXECUTOR = Executors.newSingleThreadExecutor();

    private static final Callback SEED_CALLBACK = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            SEED_EXECUTOR.execute(() -> {
                if (INSTANCE == null) return;
                DbSeeder.seedDefaults(INSTANCE);
            });
        }
    };
}
