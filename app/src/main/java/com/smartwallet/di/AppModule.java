package com.smartwallet.di;

import android.content.Context;

import com.smartwallet.data.local.ExpenseDatabase;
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
import com.smartwallet.data.local.entity.MerchantRuleEntity;
import com.smartwallet.ml.CategoryClassifier;
import com.smartwallet.ml.ReceiptParser;
import com.smartwallet.ml.ReceiptScanner;
import com.smartwallet.security.PassphraseProvider;

import java.util.List;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class AppModule {

    @Provides @Singleton
    static ExpenseDatabase provideDatabase(@ApplicationContext Context ctx,
                                           PassphraseProvider passphrase) {
        char[] pw = passphrase.acquire();
        try {
            return ExpenseDatabase.getInstance(ctx, pw);
        } finally {
            // SQLCipher copies bytes internally; we can null the passphrase array.
            java.util.Arrays.fill(pw, '\0');
        }
    }

    @Provides static ExpenseDao        expenseDao(ExpenseDatabase db)        { return db.expenseDao();        }
    @Provides static CategoryDao       categoryDao(ExpenseDatabase db)       { return db.categoryDao();       }
    @Provides static AccountDao        accountDao(ExpenseDatabase db)        { return db.accountDao();        }
    @Provides static BudgetDao         budgetDao(ExpenseDatabase db)         { return db.budgetDao();         }
    @Provides static SavingsDao        savingsDao(ExpenseDatabase db)        { return db.savingsDao();        }
    @Provides static RecurringRuleDao  recurringRuleDao(ExpenseDatabase db)  { return db.recurringRuleDao();  }
    @Provides static SplitDao          splitDao(ExpenseDatabase db)          { return db.splitDao();          }
    @Provides static TagDao            tagDao(ExpenseDatabase db)            { return db.tagDao();            }
    @Provides static MerchantRuleDao   merchantRuleDao(ExpenseDatabase db)   { return db.merchantRuleDao();   }
    @Provides static ShoppingDao       shoppingDao(ExpenseDatabase db)       { return db.shoppingDao();       }

    @Provides @Singleton
    static ReceiptParser provideParser() {
        return new ReceiptParser("INR");
    }

    @Provides @Singleton
    static CategoryClassifier provideClassifier(MerchantRuleDao merchantRuleDao,
                                                CategoryDao categoryDao) {
        // This provider may run on the main thread (injected when the dashboard is created),
        // so bootstrap the persisted user overrides off-thread — Room forbids main-thread queries.
        CategoryClassifier classifier = new CategoryClassifier();
        new Thread(() -> {
            List<MerchantRuleEntity> rules = merchantRuleDao.getAllSync();
            for (MerchantRuleEntity r : rules) {
                var cat = categoryDao.getByIdSync(r.categoryId);
                if (cat != null) classifier.learn(r.normalizedName, cat.name);
            }
        }, "classifier-bootstrap").start();
        return classifier;
    }

    @Provides @Singleton
    static ReceiptScanner provideScanner(ReceiptParser parser) {
        return new ReceiptScanner(parser);
    }
}
