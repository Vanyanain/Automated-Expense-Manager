package com.smartwallet.data.model;

import androidx.annotation.NonNull;

public class AccountBalance {
    public long accountId;
    @NonNull public String name = "";
    @NonNull public String currency = "INR";
    public long balanceMinor;
}
