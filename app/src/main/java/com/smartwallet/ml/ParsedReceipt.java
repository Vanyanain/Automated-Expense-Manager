package com.smartwallet.ml;

import androidx.annotation.Nullable;

/**
 * Structured output from {@link ReceiptParser}. All fields are nullable —
 * the parser returns whatever it could find. Per-field confidence is exposed
 * so the UI can highlight low-confidence fields for user review.
 */
public class ParsedReceipt {

    @Nullable public String merchantName;
    /** Total in minor units (e.g. cents, paise). */
    @Nullable public Long totalAmountMinor;
    @Nullable public String currency;
    /** Epoch millis. */
    @Nullable public Long date;
    @Nullable public String rawText;

    public float merchantConfidence;
    public float amountConfidence;
    public float dateConfidence;

    /** Average of non-zero per-field confidences. */
    public float overallConfidence() {
        float sum = 0f;
        int n = 0;
        if (merchantConfidence > 0) { sum += merchantConfidence; n++; }
        if (amountConfidence   > 0) { sum += amountConfidence;   n++; }
        if (dateConfidence     > 0) { sum += dateConfidence;     n++; }
        return n == 0 ? 0f : sum / n;
    }

    @Override
    public String toString() {
        return "ParsedReceipt{"
            + "merchant=" + merchantName + " (" + merchantConfidence + ")"
            + ", amount=" + totalAmountMinor + " " + currency + " (" + amountConfidence + ")"
            + ", date=" + date + " (" + dateConfidence + ")"
            + '}';
    }
}
