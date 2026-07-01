package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
    tableName = "expense_tag_xref",
    primaryKeys = { "expenseId", "tagId" },
    indices = { @Index("tagId") },
    foreignKeys = {
        @ForeignKey(
            entity = ExpenseEntity.class,
            parentColumns = "id",
            childColumns = "expenseId",
            onDelete = ForeignKey.CASCADE
        ),
        @ForeignKey(
            entity = TagEntity.class,
            parentColumns = "id",
            childColumns = "tagId",
            onDelete = ForeignKey.CASCADE
        )
    }
)
public class ExpenseTagCrossRef {

    @NonNull
    public String expenseId = "";

    public long tagId;
}
