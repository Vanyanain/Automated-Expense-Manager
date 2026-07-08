package com.smartwallet.ui.common;

import com.smartwallet.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps canonical category names to their drawable icons, mirroring
 * {@link CategoryColors} so list rows show a consistent icon + color pair.
 */
public final class CategoryIcons {

    private CategoryIcons() {}

    private static final Map<String, Integer> MAP = new HashMap<>();
    static {
        MAP.put("Food & Dining",      R.drawable.ic_cat_food);
        MAP.put("Groceries",          R.drawable.ic_cat_groceries);
        MAP.put("Travel & Transport", R.drawable.ic_cat_transport);
        MAP.put("Shopping",           R.drawable.ic_cat_shopping);
        MAP.put("Bills & Utilities",  R.drawable.ic_cat_bills);
        MAP.put("Entertainment",      R.drawable.ic_cat_movie);
        MAP.put("Health & Fitness",   R.drawable.ic_cat_health);
        MAP.put("Education",          R.drawable.ic_cat_education);
        MAP.put("Personal Care",      R.drawable.ic_cat_personal);
        MAP.put("Home",               R.drawable.ic_cat_home);
        MAP.put("Gifts & Donations",  R.drawable.ic_cat_gift);
        MAP.put("Taxes & Fees",       R.drawable.ic_cat_tax);
        MAP.put("Salary",             R.drawable.ic_cat_salary);
        MAP.put("Freelance",          R.drawable.ic_cat_freelance);
        MAP.put("Investments",        R.drawable.ic_cat_invest);
        MAP.put("Refunds",            R.drawable.ic_cat_refund);
    }

    public static int forName(String name) {
        if (name == null) return R.drawable.ic_cat_other;
        Integer id = MAP.get(name);
        return id != null ? id : R.drawable.ic_cat_other;
    }
}
