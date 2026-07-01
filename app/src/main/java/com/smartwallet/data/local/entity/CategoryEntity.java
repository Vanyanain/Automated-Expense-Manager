package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Spending categories. Seeded with a default set (Food, Travel, Groceries, ...)
 * and extensible by the user. Sub-categories are modeled via {@link #parentId}.
 */
@Entity(
    tableName = "categories",
    indices = { @Index("name"), @Index("parentId") }
)
public class CategoryEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    /** Resource name for icon (e.g. "ic_cat_food"). */
    @NonNull
    public String iconName = "ic_cat_other";

    /** Hex color, e.g. "#E85D24". */
    @NonNull
    public String colorHex = "#888780";

    /** If non-null, this is a sub-category of another. */
    @Nullable
    public Long parentId;

    /** System-seeded categories cannot be deleted, only hidden. */
    public boolean isSystem;

    public boolean isHidden;

    /** Default categories for income are separated. */
    public boolean isIncomeCategory;

    public int sortOrder;
}
