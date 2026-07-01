package com.smartwallet.data.model;

import androidx.annotation.NonNull;

public class ShoppingListSummary {
    public long listId;
    @NonNull public String name = "";
    public boolean completed;
    public int itemCount;
    public int purchasedCount;
    public long estimatedTotalMinor;
}
