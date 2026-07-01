package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Budget envelopes. Can be per-category or total ({@link #categoryId} null).
 */
@Entity(
    tableName = "budgets",
    indices = { @Index("categoryId") }
)
public class BudgetEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** WEEKLY, MONTHLY, YEARLY, CUSTOM */
    @NonNull
    public String period = "MONTHLY";

    /** For CUSTOM: epoch millis bounds. */
    @Nullable
    public Long customStartDate;

    @Nullable
    public Long customEndDate;

    /** Null = total budget across all categories. */
    @Nullable
    public Long categoryId;

    public long amountMinor;

    @NonNull
    public String currency = "INR";

    /** If true, unspent amount rolls into next period. */
    public boolean rollover;

    /** Alert thresholds as percentages (e.g. "50,75,90,100"). */
    @NonNull
    public String alertThresholds = "75,90,100";

    public boolean enabled = true;

    public long createdAt = System.currentTimeMillis();
}
