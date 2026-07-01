package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * A wallet/account: cash, credit card, debit card, UPI, bank, crypto, etc.
 * Used to track balances and source-of-funds per expense.
 */
@Entity(tableName = "accounts")
public class AccountEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    /** CASH, CREDIT_CARD, DEBIT_CARD, UPI, BANK, WALLET, CRYPTO, OTHER */
    @NonNull
    public String type = "CASH";

    @NonNull
    public String currency = "INR";

    /** Opening balance in minor units. Current balance is computed from transactions. */
    public long openingBalanceMinor;

    /** Credit cards: positive credit limit; null for non-credit accounts. */
    @Nullable
    public Long creditLimitMinor;

    /** Last 4 digits of card if applicable, for display only. */
    @Nullable
    public String cardLast4;

    @NonNull
    public String iconName = "ic_account_cash";

    @NonNull
    public String colorHex = "#1D9E75";

    public boolean archived;

    public int sortOrder;

    public long createdAt = System.currentTimeMillis();
}
