package com.smartwallet.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Money helpers. The canonical storage form is minor units (paise/cents) as a
 * {@code long}. Display goes through {@link #format(long, String)}.
 */
public final class MoneyUtil {

    private MoneyUtil() {}

    /** Per-currency minor-unit divisor (most are 100, JPY is 1, etc.). */
    private static final Map<String, Integer> MINOR_UNIT_FACTOR = new HashMap<>();
    static {
        MINOR_UNIT_FACTOR.put("JPY", 1);
        MINOR_UNIT_FACTOR.put("KRW", 1);
        MINOR_UNIT_FACTOR.put("VND", 1);
        MINOR_UNIT_FACTOR.put("BHD", 1000);
        MINOR_UNIT_FACTOR.put("KWD", 1000);
        MINOR_UNIT_FACTOR.put("OMR", 1000);
        MINOR_UNIT_FACTOR.put("JOD", 1000);
        MINOR_UNIT_FACTOR.put("TND", 1000);
    }

    public static int factorFor(@NonNull String currency) {
        Integer f = MINOR_UNIT_FACTOR.get(currency.toUpperCase(Locale.ROOT));
        return f == null ? 100 : f;
    }

    /** ₹125.50 → 12550. */
    public static long toMinor(@NonNull BigDecimal amount, @NonNull String currency) {
        int factor = factorFor(currency);
        return amount.multiply(BigDecimal.valueOf(factor))
                     .setScale(0, RoundingMode.HALF_UP)
                     .longValueExact();
    }

    /** 12550 → 125.50. */
    public static BigDecimal toMajor(long minor, @NonNull String currency) {
        return BigDecimal.valueOf(minor)
                .divide(BigDecimal.valueOf(factorFor(currency)),
                        scaleFor(currency), RoundingMode.HALF_UP);
    }

    private static int scaleFor(String currency) {
        int factor = factorFor(currency);
        return factor == 1 ? 0 : factor == 100 ? 2 : factor == 1000 ? 3 : 2;
    }

    /** Display string for an amount stored in minor units. */
    public static String format(long minor, @NonNull String currency) {
        return format(minor, currency, Locale.getDefault());
    }

    public static String format(long minor, @NonNull String currency, @NonNull Locale locale) {
        NumberFormat fmt = NumberFormat.getCurrencyInstance(locale);
        try {
            fmt.setCurrency(Currency.getInstance(currency));
        } catch (IllegalArgumentException ignored) {
            // Fall back to plain decimal formatting if currency code is non-ISO.
        }
        int scale = scaleFor(currency);
        fmt.setMinimumFractionDigits(scale);
        fmt.setMaximumFractionDigits(scale);
        return fmt.format(toMajor(minor, currency));
    }

    /** Compact symbol — useful for chart labels where space is tight. */
    public static String symbol(@Nullable String currency) {
        if (currency == null) return "";
        switch (currency.toUpperCase(Locale.ROOT)) {
            case "INR": return "\u20B9";
            case "USD": return "$";
            case "EUR": return "\u20AC";
            case "GBP": return "\u00A3";
            case "JPY":
            case "CNY": return "\u00A5";
            default:
                try { return Currency.getInstance(currency).getSymbol(Locale.getDefault()); }
                catch (Exception e) { return currency; }
        }
    }
}
