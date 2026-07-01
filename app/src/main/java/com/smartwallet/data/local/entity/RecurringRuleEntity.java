package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * A template that generates expenses on a schedule (subscriptions, rent, salary, ...).
 * A scheduled worker materializes these into {@link ExpenseEntity} rows on each occurrence.
 */
@Entity(tableName = "recurring_rules")
public class RecurringRuleEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String merchantName = "";

    public long amountMinor;

    @NonNull
    public String currency = "INR";

    @Nullable
    public Long categoryId;

    @Nullable
    public Long accountId;

    /** DAILY, WEEKLY, BIWEEKLY, MONTHLY, QUARTERLY, YEARLY, CUSTOM */
    @NonNull
    public String frequency = "MONTHLY";

    /** Interval count for CUSTOM (e.g. every 3 weeks → frequency=WEEKLY, interval=3). */
    public int intervalCount = 1;

    /** First occurrence (epoch millis). */
    public long startDate;

    @Nullable
    public Long endDate;

    /** Computed: when the next expense will be generated. */
    public long nextDueDate;

    /** Auto-create when due, or just notify and let user confirm. */
    public boolean autoCreate = true;

    public boolean enabled = true;

    @Nullable
    public String notes;

    /** Subscription-specific: trial end date. */
    @Nullable
    public Long trialEndsAt;

    public boolean isIncome;

    public long createdAt = System.currentTimeMillis();
}
