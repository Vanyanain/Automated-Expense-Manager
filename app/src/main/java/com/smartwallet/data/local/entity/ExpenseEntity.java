package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.UUID;

/**
 * Core expense record. One row per receipt/transaction.
 *
 * Notes:
 *  - id is a UUID string so records can be merged across devices without collision.
 *  - amount is stored as the minor-unit integer (e.g. paise/cents) to avoid double precision loss.
 *  - originalAmount/originalCurrency preserve the foreign-currency value before conversion.
 *  - confidence is the OCR/parser confidence (0.0 to 1.0). Below 0.6 triggers manual review.
 */
@Entity(
    tableName = "expenses",
    indices = {
        @Index("date"),
        @Index("categoryId"),
        @Index("accountId"),
        @Index("merchantName")
    },
    foreignKeys = {
        @ForeignKey(
            entity = CategoryEntity.class,
            parentColumns = "id",
            childColumns = "categoryId",
            onDelete = ForeignKey.SET_NULL
        ),
        @ForeignKey(
            entity = AccountEntity.class,
            parentColumns = "id",
            childColumns = "accountId",
            onDelete = ForeignKey.SET_NULL
        )
    }
)
public class ExpenseEntity {

    @PrimaryKey
    @NonNull
    public String id = UUID.randomUUID().toString();

    @NonNull
    public String merchantName = "";

    /** Stored in minor units of {@link #currency}. e.g. ₹125.50 → 12550 */
    public long amountMinor;

    /** ISO 4217 currency code, e.g. "INR", "USD". */
    @NonNull
    public String currency = "INR";

    /** Original foreign-currency amount if this was a travel/forex expense. */
    @Nullable
    public Long originalAmountMinor;

    @Nullable
    public String originalCurrency;

    /** Epoch millis. */
    public long date;

    @Nullable
    public Long categoryId;

    @Nullable
    public Long accountId;

    @Nullable
    public String notes;

    /** Path to local receipt image on disk; null if manual entry. */
    @Nullable
    public String receiptImagePath;

    /** Raw OCR text — kept for debugging and re-parsing on parser upgrades. */
    @Nullable
    public String rawOcrText;

    /** 0.0..1.0 — parser confidence in the extracted fields. */
    public float confidence;

    /** Source of this record: SCAN, MANUAL, SMS, VOICE, RECURRING, IMPORT. */
    @NonNull
    public String source = "MANUAL";

    /** Optional latitude/longitude where the expense was logged. */
    @Nullable
    public Double latitude;

    @Nullable
    public Double longitude;

    /** Soft delete — kept for undo and audit. */
    public boolean deleted;

    public long createdAt = System.currentTimeMillis();
    public long updatedAt = System.currentTimeMillis();

    /** If this record is part of a group/split. */
    @Nullable
    public String splitGroupId;

    /** True if this is a transfer between user's own accounts (excluded from spending). */
    public boolean isTransfer;

    /** True if income rather than expense. */
    public boolean isIncome;

    /** Recurring template id, if this row was generated from a recurring rule. */
    @Nullable
    public Long recurringRuleId;

    /** Flag for year-end tax-deductible exports. */
    public boolean taxDeductible;

    /** True while an auto-imported (SMS/voice) expense awaits user confirmation. */
    public boolean pending;

    public ExpenseEntity() { }
}
