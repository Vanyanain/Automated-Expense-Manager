package com.smartwallet.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class SavingsGoalWithProgress {
    public long goalId;
    @NonNull public String name = "";
    public long targetAmountMinor;
    public long savedMinor;
    @NonNull public String currency = "INR";
    @Nullable public Long targetDate;
    public boolean completed;

    public float progressFraction() {
        if (targetAmountMinor <= 0) return 0f;
        return Math.min(1f, (float) savedMinor / (float) targetAmountMinor);
    }
}
