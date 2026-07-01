package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * One share record per member per expense in a split.
 * If 4 people split a ₹400 dinner equally, 4 rows of amountMinor=10000 each.
 */
@Entity(
    tableName = "split_shares",
    indices = { @Index("expenseId"), @Index("groupId") },
    foreignKeys = {
        @ForeignKey(
            entity = ExpenseEntity.class,
            parentColumns = "id",
            childColumns = "expenseId",
            onDelete = ForeignKey.CASCADE
        ),
        @ForeignKey(
            entity = SplitGroupEntity.class,
            parentColumns = "id",
            childColumns = "groupId",
            onDelete = ForeignKey.CASCADE
        )
    }
)
public class SplitShareEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String expenseId = "";

    @NonNull
    public String groupId = "";

    @NonNull
    public String memberName = "";

    public long amountMinor;

    public boolean settled;

    public long createdAt = System.currentTimeMillis();
}
