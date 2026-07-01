package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "shopping_items",
    indices = { @Index("listId") },
    foreignKeys = @ForeignKey(
        entity = ShoppingListEntity.class,
        parentColumns = "id",
        childColumns = "listId",
        onDelete = ForeignKey.CASCADE
    )
)
public class ShoppingItemEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long listId;

    @NonNull
    public String name = "";

    public int quantity = 1;

    @Nullable
    public Long estimatedUnitPriceMinor;

    public boolean purchased;

    public int sortOrder;
}
