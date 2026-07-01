package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * A savings goal — target amount by a target date, with progress tracked
 * through linked contributions ({@link SavingsContributionEntity}).
 */
@Entity(tableName = "savings_goals")
public class SavingsGoalEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    @Nullable
    public String description;

    public long targetAmountMinor;

    @NonNull
    public String currency = "INR";

    /** Epoch millis. */
    @Nullable
    public Long targetDate;

    @NonNull
    public String iconName = "ic_goal_target";

    @NonNull
    public String colorHex = "#534AB7";

    public boolean completed;

    public boolean archived;

    public long createdAt = System.currentTimeMillis();
}
