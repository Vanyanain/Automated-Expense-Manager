package com.smartwallet.data.local;

import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.local.entity.CategoryEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Inserts a sensible set of default categories and one starter Cash account
 * the first time the database is created.
 *
 * The category list aligns with the keys used by
 * {@link com.smartwallet.ml.CategoryClassifier} so that classifier output maps
 * directly to a real row.
 */
final class DbSeeder {

    private DbSeeder() {}

    static void seedDefaults(ExpenseDatabase db) {
        seedCategories(db);
        seedAccounts(db);
    }

    // ---- categories ----

    private static void seedCategories(ExpenseDatabase db) {
        // The order here is the display sort order.
        Object[][] expenseSpec = {
            // name,                  icon,                color,       isIncome
            { "Food & Dining",        "ic_cat_food",       "#E85D24", false },
            { "Groceries",            "ic_cat_groceries",  "#97C459", false },
            { "Travel & Transport",   "ic_cat_transport",  "#378ADD", false },
            { "Shopping",             "ic_cat_shopping",   "#D4537E", false },
            { "Bills & Utilities",    "ic_cat_bills",      "#EF9F27", false },
            { "Entertainment",        "ic_cat_movie",      "#7F77DD", false },
            { "Health & Fitness",     "ic_cat_health",     "#E24B4A", false },
            { "Education",            "ic_cat_education",  "#1D9E75", false },
            { "Personal Care",        "ic_cat_personal",   "#F0997B", false },
            { "Home",                 "ic_cat_home",       "#888780", false },
            { "Gifts & Donations",    "ic_cat_gift",       "#ED93B1", false },
            { "Taxes & Fees",         "ic_cat_tax",        "#5F5E5A", false },
            { "Other",                "ic_cat_other",      "#B4B2A9", false },

            // Income categories
            { "Salary",               "ic_cat_salary",     "#1D9E75", true  },
            { "Freelance",            "ic_cat_freelance",  "#0F6E56", true  },
            { "Investments",          "ic_cat_invest",     "#534AB7", true  },
            { "Refunds",              "ic_cat_refund",     "#1D9E75", true  },
            { "Other Income",         "ic_cat_other",      "#888780", true  }
        };

        List<CategoryEntity> rows = new ArrayList<>(expenseSpec.length);
        int order = 0;
        for (Object[] row : expenseSpec) {
            CategoryEntity c = new CategoryEntity();
            c.name             = (String)  row[0];
            c.iconName         = (String)  row[1];
            c.colorHex         = (String)  row[2];
            c.isIncomeCategory = (Boolean) row[3];
            c.isSystem         = true;
            c.sortOrder        = order++;
            rows.add(c);
        }
        db.categoryDao().insertAll(rows);
    }

    // ---- accounts ----

    private static void seedAccounts(ExpenseDatabase db) {
        AccountEntity cash = new AccountEntity();
        cash.name = "Cash";
        cash.type = "CASH";
        cash.iconName = "ic_account_cash";
        cash.colorHex = "#1D9E75";
        cash.sortOrder = 0;
        db.accountDao().insert(cash);
    }
}
