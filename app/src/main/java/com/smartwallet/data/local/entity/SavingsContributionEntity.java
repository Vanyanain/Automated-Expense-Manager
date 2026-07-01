package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "savings_contributions",
    indices = { @Index("goalId") },
    foreignKeys = @ForeignKey(
        entity = SavingsGoalEntity.class,
        parentColumns = "id",
        childColumns = "goalId",
        onDelete = ForeignKey.CASCADE
    )
)
public class SavingsContributionEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long goalId;

    public long amountMinor;

    public long date;

    @Nullable
    public String note;

    @NonNull
    public String currency = "INR";
}
