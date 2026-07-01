package com.smartwallet.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Learned merchant → category mapping. Updated whenever the user manually
 * re-categorizes an expense, so the classifier improves over time.
 *
 * Normalized merchant name (lower-case, trimmed, punctuation stripped) is used
 * as the lookup key.
 */
@Entity(
    tableName = "merchant_rules",
    indices = { @Index(value = "normalizedName", unique = true) }
)
public class MerchantRuleEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String normalizedName = "";

    /** Display name (preserves original casing). */
    @NonNull
    public String displayName = "";

    public long categoryId;

    /** How many times the user has confirmed this mapping. */
    public int confirmCount = 1;

    /** Did the user explicitly set this, or was it seeded by the system? */
    public boolean userDefined;

    public long updatedAt = System.currentTimeMillis();
}
