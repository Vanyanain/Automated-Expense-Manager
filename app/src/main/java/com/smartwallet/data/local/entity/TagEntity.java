package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Free-form tags applied to expenses (e.g. "business-trip", "reimbursable", "gift").
 * Many-to-many with expenses via {@link ExpenseTagCrossRef}.
 */
@Entity(
    tableName = "tags",
    indices = { @Index(value = "name", unique = true) }
)
public class TagEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    @NonNull
    public String colorHex = "#534AB7";

    public int usageCount;
}
